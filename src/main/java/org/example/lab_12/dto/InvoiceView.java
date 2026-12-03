package org.example.lab_12.dto;

import java.util.List;

public record InvoiceView(
        String invoiceNumber,
        String formattedDate,
        String zoneId,
        String customerName,
        String customerEmail,
        String statusLabel,
        List<InvoiceLineView> lines,
        String subtotalFormatted,
        boolean hasDiscount,
        String discountPercent,
        String discountAmountFormatted,
        String grandTotalFormatted
) {
}