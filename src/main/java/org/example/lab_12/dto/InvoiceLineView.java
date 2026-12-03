package org.example.lab_12.dto;

public record InvoiceLineView(
        String productName,
        int quantity,
        String unitPriceFormatted,
        String lineTotalFormatted
) {
}