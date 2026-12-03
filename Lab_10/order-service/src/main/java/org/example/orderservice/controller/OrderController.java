package org.example.orderservice.controller;

import lombok.RequiredArgsConstructor;
import org.example.orderservice.dto.CreateOrderRequest;
import org.example.orderservice.dto.OrderQuoteResponse;
import org.example.orderservice.dto.OrderResponse;
import org.example.orderservice.service.IdempotentOrderService;
import org.example.orderservice.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final IdempotentOrderService idempotentOrderService;

    @GetMapping("/quote")
    public OrderQuoteResponse getQuote(
            @RequestParam String productId,
            @RequestParam String customerId,
            @RequestParam(defaultValue = "1") int quantity
    ) {
        return orderService.calculateQuote(productId, customerId, quantity);
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreateOrderRequest request
    ) {
        return idempotentOrderService.createOrderWithIdempotency(idempotencyKey, request);
    }
}