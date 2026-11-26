package org.example.lab_6;

import org.example.lab_6.entity.OrderEntity;
import org.example.lab_6.entity.OrderStatus;
import org.example.lab_6.repository.OrderRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.LocalDateTime;
import java.util.List;

@SpringBootApplication
public class Lab6Application {

    public static void main(String[] args) {
        SpringApplication.run(Lab6Application.class, args);
    }

    @Bean
    public CommandLineRunner seedDemoOrders(OrderRepository orderRepository) {
        return args -> {
            if (orderRepository.count() == 0) {
                orderRepository.saveAll(List.of(
                        OrderEntity.builder()
                                .orderNumber("ORD-1001")
                                .customerEmail("client1@example.com")
                                .status(OrderStatus.PENDING_PAYMENT)
                                .reminderSent(false)
                                .archived(false)
                                .retryCount(0)
                                .createdAt(LocalDateTime.now().minusHours(2))
                                .build(),
                        OrderEntity.builder()
                                .orderNumber("ORD-1002-FAIL")
                                .customerEmail("fail-client@example.com")
                                .status(OrderStatus.PENDING_PAYMENT)
                                .reminderSent(false)
                                .archived(false)
                                .retryCount(0)
                                .createdAt(LocalDateTime.now().minusHours(1))
                                .build(),
                        OrderEntity.builder()
                                .orderNumber("ORD-0999-OLD")
                                .customerEmail("old@example.com")
                                .status(OrderStatus.CANCELLED)
                                .reminderSent(false)
                                .archived(false)
                                .retryCount(0)
                                .createdAt(LocalDateTime.now().minusDays(10))
                                .build()
                ));
            }
        };
    }
}