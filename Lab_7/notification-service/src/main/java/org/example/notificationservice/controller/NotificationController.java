package org.example.notificationservice.controller;

import lombok.extern.slf4j.Slf4j;
import org.example.common.dto.NotificationRequest;
import org.example.common.dto.NotificationResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @PostMapping
    public NotificationResponse sendNotification(@RequestBody NotificationRequest request) {
        log.info("Sending notification for order {} to {}: {}",
                request.getOrderNumber(), request.getCustomerEmail(), request.getMessage());

        return new NotificationResponse(
                request.getOrderNumber(),
                "SENT",
                "Notification delivered to " + request.getCustomerEmail()
        );
    }
}