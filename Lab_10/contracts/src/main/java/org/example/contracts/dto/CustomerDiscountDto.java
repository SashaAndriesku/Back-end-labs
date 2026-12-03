package org.example.contracts.dto;

public record CustomerDiscountDto(
        String customerId,
        double discountPercent,
        String loyaltyTier
) {
}