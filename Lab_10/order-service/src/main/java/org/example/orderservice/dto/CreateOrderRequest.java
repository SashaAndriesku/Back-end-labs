package org.example.orderservice.dto;

public record CreateOrderRequest(
        String productId,
        String customerId,
        int quantity
) {
}