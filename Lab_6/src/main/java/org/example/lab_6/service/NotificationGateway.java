package org.example.lab_6.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class NotificationGateway {

    public void sendReminderEmail(String email, String orderNumber, String channel) {
        if (email != null && email.contains("fail")) {
            throw new RuntimeException("SMTP server unavailable for " + email);
        }
        log.info("[EMAIL - {}] Sent payment reminder to {} for order {}", channel, email, orderNumber);
    }
}