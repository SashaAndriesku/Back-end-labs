package org.example.orderservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.orderservice.domain.entity.IdempotencyRecord;
import org.example.orderservice.dto.CreateOrderRequest;
import org.example.orderservice.dto.OrderResponse;
import org.example.orderservice.repository.IdempotencyRecordRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotentOrderService {

    private final OrderService orderService;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final ObjectMapper objectMapper;

    public ResponseEntity<OrderResponse> createOrderWithIdempotency(String idempotencyKey, CreateOrderRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            log.info("Processing order without Idempotency-Key for customerId={}", request.customerId());
            OrderResponse created = orderService.createOrder(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        }

        Optional<IdempotencyRecord> existing = idempotencyRepository
                .findByCustomerIdAndIdempotencyKey(request.customerId(), idempotencyKey);

        if (existing.isPresent()) {
            log.info("[IDEMPOTENCY-HIT] Returning cached response for customerId='{}', key='{}'",
                    request.customerId(), idempotencyKey);
            return deserializeResponse(existing.get());
        }

        OrderResponse created = orderService.createOrder(request);

        try {
            String serializedBody = objectMapper.writeValueAsString(created);
            IdempotencyRecord record = IdempotencyRecord.builder()
                    .customerId(request.customerId())
                    .idempotencyKey(idempotencyKey)
                    .responseStatus(HttpStatus.CREATED.value())
                    .responseBody(serializedBody)
                    .createdAt(Instant.now())
                    .build();
            idempotencyRepository.save(record);
            log.info("[IDEMPOTENCY-SAVED] Stored response for customerId='{}', key='{}', orderId={}",
                    request.customerId(), idempotencyKey, created.orderId());
        } catch (DataIntegrityViolationException concurrentEx) {
            return idempotencyRepository.findByCustomerIdAndIdempotencyKey(request.customerId(), idempotencyKey)
                    .map(this::deserializeResponse)
                    .orElseThrow(() -> concurrentEx);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize order response for idempotency storage", e);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    private ResponseEntity<OrderResponse> deserializeResponse(IdempotencyRecord record) {
        try {
            OrderResponse body = objectMapper.readValue(record.getResponseBody(), OrderResponse.class);
            return ResponseEntity.status(record.getResponseStatus()).body(body);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize stored idempotency response", e);
        }
    }
}