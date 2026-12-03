package org.example.orderservice.adapter.resilient;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.example.contracts.dto.StockAvailabilityDto;
import org.example.orderservice.domain.port.StockAvailabilityLookup;
import org.example.orderservice.exception.CatalogCircuitOpenException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
public class ResilientStockAvailabilityLookup implements StockAvailabilityLookup {

    private final StockAvailabilityLookup delegate;

    public ResilientStockAvailabilityLookup(@Qualifier("baseCatalogAdapter") StockAvailabilityLookup delegate) {
        this.delegate = delegate;
    }

    @Override
    @CircuitBreaker(name = "catalogStock", fallbackMethod = "stockCircuitOpenFallback")
    @Retry(name = "catalogStock")
    public StockAvailabilityDto lookupStock(String productId) {
        return delegate.lookupStock(productId);
    }

    @SuppressWarnings("unused")
    private StockAvailabilityDto stockCircuitOpenFallback(String productId, CallNotPermittedException ex) {
        throw new CatalogCircuitOpenException(
                "Circuit breaker 'catalogStock' is OPEN. Fast-failing stock lookup for productId=" + productId, ex);
    }
}