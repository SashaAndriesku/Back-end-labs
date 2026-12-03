package org.example.orderservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
        UUID orderId,
        String productId,
        String customerId,
        int quantity,
        BigDecimal totalPrice,
        String currency,
        String status,
        Instant createdAt
) {
}