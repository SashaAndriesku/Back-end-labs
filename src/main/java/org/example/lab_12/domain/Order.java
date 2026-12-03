package org.example.lab_12.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record Order(
        Long id,
        String orderNumber,
        String customerName,
        String customerEmail,
        Instant createdAt,
        String status,
        BigDecimal discountPercent,
        List<OrderItem> items
) {
}