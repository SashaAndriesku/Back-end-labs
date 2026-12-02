package org.example.orderservice.service;

import java.math.BigDecimal;

public record OrderQuoteResponse(
        String productId,
        String customerId,
        int requestedQuantity,
        boolean available,
        int availableStock,
        BigDecimal unitPrice,
        String currency,
        double discountPercent,
        String loyaltyTier,
        BigDecimal totalPrice
) {}