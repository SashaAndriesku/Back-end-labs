package org.example.orderservice.adapter.resilient;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.orderservice.domain.port.CustomerDiscountLookup;
import org.example.orderservice.exception.CatalogCircuitOpenException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
public class ResilientCustomerDiscountLookup implements CustomerDiscountLookup {

    private final CustomerDiscountLookup delegate;

    public ResilientCustomerDiscountLookup(@Qualifier("baseCatalogAdapter") CustomerDiscountLookup delegate) {
        this.delegate = delegate;
    }

    @Override
    @CircuitBreaker(name = "catalogDiscount", fallbackMethod = "discountCircuitOpenFallback")
    @Retry(name = "catalogDiscount")
    public CustomerDiscountDto lookupDiscount(String customerId) {
        return delegate.lookupDiscount(customerId);
    }

    @SuppressWarnings("unused")
    private CustomerDiscountDto discountCircuitOpenFallback(String customerId, CallNotPermittedException ex) {
        throw new CatalogCircuitOpenException(
                "Circuit breaker 'catalogDiscount' is OPEN. Fast-failing discount lookup for customerId=" + customerId, ex);
    }
}