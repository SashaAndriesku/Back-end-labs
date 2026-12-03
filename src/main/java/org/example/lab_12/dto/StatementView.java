package org.example.lab_12.dto;

public record StatementView(
        String documentNumber,
        String issuedAtFormatted,
        String zoneId,
        String customerName,
        String orderNumber,
        String totalFormatted
) {
}