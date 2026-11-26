package org.example.lab_6.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.lab_6.entity.OrderEntity;
import org.example.lab_6.entity.OrderStatus;
import org.example.lab_6.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderMaintenanceService {

    private final OrderRepository orderRepository;
    private final NotificationGateway notificationGateway;

    @Transactional
    public int sendPendingPaymentReminders(String channel, int maxRetries) {
        List<OrderEntity> pendingOrders = orderRepository
                .findByStatusAndReminderSentFalseAndRetryCountLessThan(OrderStatus.PENDING_PAYMENT, maxRetries);

        int processedCount = 0;

        for (OrderEntity order : pendingOrders) {
            try {
                notificationGateway.sendReminderEmail(order.getCustomerEmail(), order.getOrderNumber(), channel);
                order.setReminderSent(true);
                order.setLastError(null);
                processedCount++;
            } catch (Exception ex) {
                int nextAttempt = order.getRetryCount() + 1;
                order.setRetryCount(nextAttempt);
                order.setLastError(ex.getMessage());

                if (nextAttempt >= maxRetries) {
                    order.setStatus(OrderStatus.FAILED);
                    log.error("[REMINDER] Order {} reached max retries ({}) and marked FAILED: {}",
                            order.getOrderNumber(), maxRetries, ex.getMessage());
                } else {
                    log.warn("[REMINDER] Failed attempt {}/{} for order {}: {}",
                            nextAttempt, maxRetries, order.getOrderNumber(), ex.getMessage());
                }
            }
            orderRepository.save(order);
        }

        return processedCount;
    }

    @Transactional
    public int archiveCancelledOrders(int retentionDays) {
        LocalDateTime threshold = LocalDateTime.now().minusDays(retentionDays);
        List<OrderEntity> outdatedOrders = orderRepository
                .findByStatusAndArchivedFalseAndCreatedAtBefore(OrderStatus.CANCELLED, threshold);

        for (OrderEntity order : outdatedOrders) {
            order.setArchived(true);
            orderRepository.save(order);
            log.info("[CLEANUP] Archived cancelled order {} (created at {})",
                    order.getOrderNumber(), order.getCreatedAt());
        }

        return outdatedOrders.size();
    }
}