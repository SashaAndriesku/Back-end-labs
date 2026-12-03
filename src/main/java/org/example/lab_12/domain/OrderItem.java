package org.example.lab_12.domain;

import java.math.BigDecimal;

public record OrderItem(
        String productName,
        int quantity,
        BigDecimal unitPrice
) {
}