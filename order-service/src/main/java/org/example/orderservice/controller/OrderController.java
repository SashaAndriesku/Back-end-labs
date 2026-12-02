package org.example.orderservice.controller;

import lombok.RequiredArgsConstructor;
import org.example.orderservice.service.OrderQuoteResponse;
import org.example.orderservice.service.OrderQuoteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderQuoteService orderQuoteService;

    @GetMapping("/quote")
    public OrderQuoteResponse getOrderQuote(
            @RequestParam String productId,
            @RequestParam String customerId,
            @RequestParam(defaultValue = "1") int quantity
    ) {
        return orderQuoteService.calculateQuote(productId, customerId, quantity);
    }
}