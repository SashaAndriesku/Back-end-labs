package org.example.lab_6.repository;

import org.example.lab_6.entity.OrderEntity;
import org.example.lab_6.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    List<OrderEntity> findByStatusAndReminderSentFalseAndRetryCountLessThan(
            OrderStatus status,
            int maxRetries
    );

    List<OrderEntity> findByStatusAndArchivedFalseAndCreatedAtBefore(
            OrderStatus status,
            LocalDateTime threshold
    );
}