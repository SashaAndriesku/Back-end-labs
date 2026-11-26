package org.example.orderservice.controller;

import lombok.RequiredArgsConstructor;
import org.example.common.dto.NotificationResponse;
import org.example.orderservice.service.OrderService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public NotificationResponse placeOrder(@RequestParam String orderNumber,
                                           @RequestParam String customerEmail) {
        return orderService.createOrder(orderNumber, customerEmail);
    }
}