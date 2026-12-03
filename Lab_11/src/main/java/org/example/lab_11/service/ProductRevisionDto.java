package org.example.lab_11.service;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductRevisionDto(
        Integer revisionNumber,
        String revisionType,
        Instant revisionTimestamp,
        String changedBy,
        Long productId,
        String sku,
        String name,
        BigDecimal price
) {
}