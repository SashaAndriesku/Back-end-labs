package org.example.orderservice.repository;

import org.example.orderservice.domain.entity.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, Long> {
    Optional<IdempotencyRecord> findByCustomerIdAndIdempotencyKey(String customerId, String idempotencyKey);
}