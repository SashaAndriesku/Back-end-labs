package org.example.lab_12.service;

import org.example.lab_12.config.ReportProperties;
import org.example.lab_12.domain.Order;
import org.example.lab_12.domain.OrderItem;
import org.example.lab_12.domain.OrderRepository;
import org.example.lab_12.dto.InvoiceLineView;
import org.example.lab_12.dto.InvoiceView;
import org.example.lab_12.dto.OrderRowView;
import org.example.lab_12.dto.OrdersListReportView;
import org.example.lab_12.dto.StatementView;
import org.example.lab_12.exception.ReportGenerationException;
import org.example.lab_12.exception.ReportLimitExceededException;
import org.example.lab_12.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ReportingService {

    private static final Logger log = LoggerFactory.getLogger(ReportingService.class);
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final OrderRepository orderRepository;
    private final PdfRendererService pdfRendererService;
    private final ReportProperties properties;

    public ReportingService(
            OrderRepository orderRepository,
            PdfRendererService pdfRendererService,
            ReportProperties properties
    ) {
        this.orderRepository = orderRepository;
        this.pdfRendererService = pdfRendererService;
        this.properties = properties;
    }

    public byte[] generateOrderInvoicePdf(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Замовлення з ID " + orderId + " не знайдено"));

        ZoneId zone = ZoneId.of(properties.zoneId());
        List<InvoiceLineView> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderItem item : order.items()) {
            BigDecimal lineTotal = item.unitPrice()
                    .multiply(BigDecimal.valueOf(item.quantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
            lines.add(new InvoiceLineView(
                    item.productName(),
                    item.quantity(),
                    formatMoney(item.unitPrice()),
                    formatMoney(lineTotal)
            ));
        }

        boolean hasDiscount = order.discountPercent() != null
                && order.discountPercent().compareTo(BigDecimal.ZERO) > 0;
        BigDecimal discountAmount = hasDiscount
                ? subtotal.multiply(order.discountPercent())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal grandTotal = subtotal.subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);

        InvoiceView view = new InvoiceView(
                order.orderNumber(),
                DATE_TIME_FMT.format(order.createdAt().atZone(zone)),
                zone.getId(),
                order.customerName(),
                order.customerEmail(),
                translateStatus(order.status()),
                lines,
                formatMoney(subtotal),
                hasDiscount,
                hasDiscount ? order.discountPercent().stripTrailingZeros().toPlainString() : "0",
                formatMoney(discountAmount),
                formatMoney(grandTotal)
        );

        return pdfRendererService.renderPdf("invoice.ftlh", Map.of("invoice", view));
    }

    public byte[] generateOrdersListPdf(Integer limitParam) {
        List<Order> allOrders = orderRepository.findAllSorted();
        int effectiveLimit = (limitParam != null && limitParam > 0) ? limitParam : properties.pdfMaxRows();

        if (allOrders.size() > effectiveLimit) {
            throw new ReportLimitExceededException(
                    "Кількість записів (" + allOrders.size() + ") перевищує максимально дозволений ліміт для PDF ("
                            + effectiveLimit + "). Використайте потоковий CSV-експорт (/api/reports/orders/export.csv)."
            );
        }

        ZoneId zone = ZoneId.of(properties.zoneId());
        List<OrderRowView> rows = new ArrayList<>();
        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (Order order : allOrders) {
            BigDecimal orderTotal = calculateGrandTotal(order);
            totalRevenue = totalRevenue.add(orderTotal);
            rows.add(new OrderRowView(
                    order.orderNumber(),
                    order.customerName(),
                    DATE_TIME_FMT.format(order.createdAt().atZone(zone)),
                    translateStatus(order.status()),
                    formatMoney(orderTotal)
            ));
        }

        OrdersListReportView reportView = new OrdersListReportView(
                DATE_TIME_FMT.format(Instant.now().atZone(zone)),
                zone.getId(),
                rows.size(),
                formatMoney(totalRevenue),
                rows
        );

        return pdfRendererService.renderPdf("orders-list.ftlh", Map.of("report", reportView));
    }

    public void streamOrdersCsv(OutputStream outputStream) {
        ZoneId zone = ZoneId.of(properties.zoneId());
        int pageSize = Math.max(1, properties.csvPageSize());

        try {
            outputStream.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8));
            writer.write("OrderNumber;CustomerName;CustomerEmail;CreatedAt;Status;GrandTotalUAH\n");

            int page = 0;
            while (true) {
                List<Order> batch = orderRepository.findPage(page, pageSize);
                if (batch.isEmpty()) {
                    break;
                }
                for (Order order : batch) {
                    BigDecimal total = calculateGrandTotal(order);
                    writer.write(String.join(";",
                            escapeCsv(order.orderNumber()),
                            escapeCsv(order.customerName()),
                            escapeCsv(order.customerEmail()),
                            escapeCsv(DATE_TIME_FMT.format(order.createdAt().atZone(zone))),
                            escapeCsv(translateStatus(order.status())),
                            total.toPlainString()
                    ));
                    writer.write("\n");
                }
                writer.flush();
                page++;
            }
        } catch (IOException e) {
            throw new ReportGenerationException("Помилка потокового експорту CSV: " + e.getMessage(), e);
        }
    }

    public IdempotentDocumentResult getOrCreateIdempotentStatementPdf(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Замовлення з ID " + orderId + " не знайдено"));

        Path storageDir = Path.of(properties.storageDir());
        String fileName = "statement-order-" + orderId + ".pdf";
        Path targetFile = storageDir.resolve(fileName);

        try {
            Files.createDirectories(storageDir);
            if (Files.exists(targetFile) && Files.size(targetFile) > 0) {
                log.info("Повертаємо вже збережений ідемпотентний PDF з диска: {}", targetFile.toAbsolutePath());
                return new IdempotentDocumentResult(fileName, Files.readAllBytes(targetFile), true);
            }

            ZoneId zone = ZoneId.of(properties.zoneId());
            BigDecimal total = calculateGrandTotal(order);
            StatementView statementView = new StatementView(
                    "ACT-" + order.orderNumber(),
                    DATE_TIME_FMT.format(Instant.now().atZone(zone)),
                    zone.getId(),
                    order.customerName(),
                    order.orderNumber(),
                    formatMoney(total)
            );

            byte[] pdfBytes = pdfRendererService.renderPdf("statement.ftlh", Map.of("statement", statementView));
            Files.write(targetFile, pdfBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("Згенеровано та збережено новий ідемпотентний PDF: {}", targetFile.toAbsolutePath());
            return new IdempotentDocumentResult(fileName, pdfBytes, false);
        } catch (IOException e) {
            throw new ReportGenerationException("Помилка доступу до сховища документів: " + e.getMessage(), e);
        }
    }

    public byte[] renderBrokenTemplateDemo() {
        return pdfRendererService.renderPdf("broken-demo.ftlh", Map.of());
    }

    public void mutateOrderForIdempotencyCheck(Long orderId, String newCustomerName) {
        Order existing = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Замовлення з ID " + orderId + " не знайдено"));
        orderRepository.save(new Order(
                existing.id(),
                existing.orderNumber(),
                newCustomerName,
                existing.customerEmail(),
                existing.createdAt(),
                existing.status(),
                existing.discountPercent(),
                existing.items()
        ));
    }

    private BigDecimal calculateGrandTotal(Order order) {
        BigDecimal subtotal = order.items().stream()
                .map(i -> i.unitPrice().multiply(BigDecimal.valueOf(i.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        if (order.discountPercent() != null && order.discountPercent().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal discount = subtotal.multiply(order.discountPercent())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            return subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        }
        return subtotal;
    }

    private String formatMoney(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("uk-UA"));
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
        return df.format(value);
    }

    private String translateStatus(String status) {
        return switch (status) {
            case "PAID" -> "Оплачено";
            case "CONFIRMED" -> "Підтверджено";
            case "PENDING" -> "Очікує оплати";
            default -> status;
        };
    }

    private String escapeCsv(String raw) {
        if (raw == null) {
            return "";
        }
        String escaped = raw.replace("\"", "\"\"");
        if (escaped.contains(";") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    public record IdempotentDocumentResult(String fileName, byte[] content, boolean fromCache) {
    }
}