package org.example.lab_12.dto;

public record OrderRowView(
        String orderNumber,
        String customerName,
        String createdAtFormatted,
        String statusLabel,
        String totalFormatted
) {
}