package org.example.orderservice.adapter.resilient;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.example.contracts.dto.ProductPriceDto;
import org.example.orderservice.domain.port.ProductPriceLookup;
import org.example.orderservice.exception.CatalogCircuitOpenException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
public class ResilientProductPriceLookup implements ProductPriceLookup {

    private final ProductPriceLookup delegate;

    public ResilientProductPriceLookup(@Qualifier("baseCatalogAdapter") ProductPriceLookup delegate) {
        this.delegate = delegate;
    }

    @Override
    @CircuitBreaker(name = "catalogPrice", fallbackMethod = "priceCircuitOpenFallback")
    @Retry(name = "catalogPrice")
    public ProductPriceDto lookupPrice(String productId) {
        return delegate.lookupPrice(productId);
    }

    @SuppressWarnings("unused")
    private ProductPriceDto priceCircuitOpenFallback(String productId, CallNotPermittedException ex) {
        throw new CatalogCircuitOpenException(
                "Circuit breaker 'catalogPrice' is OPEN. Fast-failing price lookup for productId=" + productId, ex);
    }
}