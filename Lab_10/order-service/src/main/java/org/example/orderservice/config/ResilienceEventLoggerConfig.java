package org.example.orderservice.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class ResilienceEventLoggerConfig {

    private final RetryRegistry retryRegistry;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    @PostConstruct
    public void registerEventListeners() {
        retryRegistry.getAllRetries().forEach(retry ->
                retry.getEventPublisher().onRetry(event ->
                        log.warn("[RESILIENCE-RETRY] Instance='{}', attempt=#{}, lastException='{}'",
                                event.getName(),
                                event.getNumberOfRetryAttempts(),
                                event.getLastThrowable() != null ? event.getLastThrowable().getMessage() : "none")
                )
        );

        circuitBreakerRegistry.getAllCircuitBreakers().forEach(cb ->
                cb.getEventPublisher().onStateTransition(event ->
                        log.warn("[RESILIENCE-CIRCUIT-BREAKER] Instance='{}', state transition: {} -> {}",
                                event.getCircuitBreakerName(),
                                event.getStateTransition().getFromState(),
                                event.getStateTransition().getToState())
                )
        );
    }
}