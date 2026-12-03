package org.example.orderservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.example.orderservice.domain.entity.OrderEntity;
import org.example.orderservice.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderProcessingScheduler {

    private final OrderRepository orderRepository;

    @Value("${server.port:8081}")
    private String serverPort;

    @Scheduled(fixedRateString = "${scheduler.order-sync.fixed-rate-ms:10000}")
    @SchedulerLock(
            name = "processCreatedOrdersTask",
            lockAtLeastFor = "${scheduler.order-sync.lock-at-least:PT8S}",
            lockAtMostFor = "${scheduler.order-sync.lock-at-most:PT25S}"
    )
    @Transactional
    public void processPendingOrders() {
        List<OrderEntity> createdOrders = orderRepository.findByStatus("CREATED");
        log.info("[SHEDLOCK-TASK] Instance on port {} acquired lock. Found {} CREATED orders to process.",
                serverPort, createdOrders.size());

        for (OrderEntity order : createdOrders) {
            order.setStatus("PROCESSED");
        }
        if (!createdOrders.isEmpty()) {
            orderRepository.saveAll(createdOrders);
            log.info("[SHEDLOCK-TASK] Instance on port {} transitioned {} orders to PROCESSED.",
                    serverPort, createdOrders.size());
        }
    }
}