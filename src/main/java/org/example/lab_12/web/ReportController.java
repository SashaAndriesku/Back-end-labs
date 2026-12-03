package org.example.lab_12.web;

import org.example.lab_12.service.ReportingService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportingService reportingService;

    public ReportController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/orders/{id}/invoice.pdf")
    public ResponseEntity<byte[]> getOrderInvoice(@PathVariable Long id) {
        byte[] pdf = reportingService.generateOrderInvoicePdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename("invoice-" + id + ".pdf", StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/orders/list.pdf")
    public ResponseEntity<byte[]> getOrdersListPdf(@RequestParam(required = false) Integer maxRows) {
        byte[] pdf = reportingService.generateOrdersListPdf(maxRows);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename("orders-registry.pdf", StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/orders/export.csv")
    public ResponseEntity<StreamingResponseBody> exportOrdersCsv() {
        StreamingResponseBody stream = reportingService::streamOrdersCsv;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("orders-export.csv", StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(stream);
    }

    @GetMapping("/orders/{id}/statement.pdf")
    public ResponseEntity<byte[]> getIdempotentStatement(@PathVariable Long id) {
        ReportingService.IdempotentDocumentResult result = reportingService.getOrCreateIdempotentStatementPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(result.fileName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Document-Source", result.fromCache() ? "DISK_CACHE" : "NEWLY_GENERATED")
                .contentType(MediaType.APPLICATION_PDF)
                .body(result.content());
    }

    @PatchMapping("/orders/{id}/customer")
    public ResponseEntity<?> updateCustomerName(
            @PathVariable Long id,
            @RequestParam String name
    ) {
        reportingService.mutateOrderForIdempotencyCheck(id, name);
        return ResponseEntity.ok(Map.of(
                "status", "UPDATED",
                "orderId", String.valueOf(id),
                "newCustomerName", name
        ));
    }

    @GetMapping("/broken-demo.pdf")
    public ResponseEntity<byte[]> brokenTemplateDemo() {
        byte[] pdf = reportingService.renderBrokenTemplateDemo();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}