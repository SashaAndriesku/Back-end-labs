package org.example.lab_12.dto;

import java.util.List;

public record OrdersListReportView(
        String generatedAt,
        String zoneId,
        int totalCount,
        String totalRevenueFormatted,
        List<OrderRowView> rows
) {
}