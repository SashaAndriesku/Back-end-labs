package org.example.contracts.dto;

import java.math.BigDecimal;

public record ProductPriceDto(
        String productId,
        BigDecimal price,
        String currency
) {
}