package org.example.orderservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.common.dto.NotificationRequest;
import org.example.common.dto.NotificationResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final RestClient notificationRestClient;

    public NotificationResponse createOrder(String orderNumber, String customerEmail) {
        log.info("Creating order {} for {}", orderNumber, customerEmail);

        NotificationRequest request = new NotificationRequest(
                orderNumber,
                customerEmail,
                "Your order " + orderNumber + " has been created!"
        );

        return notificationRestClient.post()
                .uri("/api/notifications")
                .body(request)
                .retrieve()
                .body(NotificationResponse.class);
    }
}