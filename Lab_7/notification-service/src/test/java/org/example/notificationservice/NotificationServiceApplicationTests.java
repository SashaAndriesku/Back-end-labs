package org.example.notificationservice;

import org.example.common.dto.NotificationRequest;
import org.example.common.dto.NotificationResponse;
import org.example.notificationservice.controller.NotificationController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class NotificationServiceApplicationTests {

    @Autowired
    private NotificationController controller;

    @Test
    void shouldSendNotificationSuccessfully() {
        NotificationRequest request = new NotificationRequest(
                "ORD-1001", "client@example.com", "Order confirmed"
        );

        NotificationResponse response = controller.sendNotification(request);

        assertNotNull(response);
        assertEquals("ORD-1001", response.getOrderNumber());
        assertEquals("SENT", response.getStatus());
    }
}