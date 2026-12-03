package org.example.contracts.dto;

public record StockAvailabilityDto(
        String productId,
        int availableQuantity,
        boolean inStock
) {
}