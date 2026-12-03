package org.example.catalogservice.service;

import lombok.extern.slf4j.Slf4j;
import org.example.catalogservice.exception.ResourceNotFoundException;
import org.example.catalogservice.exception.TemporaryCatalogFailureException;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class CatalogDataService {

    private final AtomicInteger flakyCounter = new AtomicInteger(0);

    private final Map<String, ProductPriceDto> prices = Map.of(
            "PROD-1", new ProductPriceDto("PROD-1", new BigDecimal("1299.99"), "UAH"),
            "PROD-2", new ProductPriceDto("PROD-2", new BigDecimal("499.50"), "UAH"),
            "PROD-3", new ProductPriceDto("PROD-3", new BigDecimal("2500.00"), "UAH"),
            "FLAKY-1", new ProductPriceDto("FLAKY-1", new BigDecimal("750.00"), "UAH")
    );

    private final Map<String, StockAvailabilityDto> stocks = Map.of(
            "PROD-1", new StockAvailabilityDto("PROD-1", 15, true),
            "PROD-2", new StockAvailabilityDto("PROD-2", 0, false),
            "PROD-3", new StockAvailabilityDto("PROD-3", 42, true),
            "FLAKY-1", new StockAvailabilityDto("FLAKY-1", 10, true),
            "BROKEN-1", new StockAvailabilityDto("BROKEN-1", 5, true)
    );

    private final Map<String, CustomerDiscountDto> discounts = Map.of(
            "CUST-1", new CustomerDiscountDto("CUST-1", 10.0, "SILVER"),
            "CUST-2", new CustomerDiscountDto("CUST-2", 20.0, "GOLD"),
            "CUST-3", new CustomerDiscountDto("CUST-3", 0.0, "STANDARD")
    );

    public ProductPriceDto getPrice(String productId) {
        if ("BROKEN-1".equals(productId)) {
            log.warn("Simulating permanent backend failure for productId={}", productId);
            throw new TemporaryCatalogFailureException("Simulated upstream failure for " + productId);
        }
        if ("FLAKY-1".equals(productId)) {
            int attempt = flakyCounter.incrementAndGet();
            if (attempt % 3 != 0) {
                log.warn("Simulating transient failure #{} for productId={}", attempt, productId);
                throw new TemporaryCatalogFailureException("Transient upstream glitch #" + attempt);
            }
            log.info("Transient failure recovered on attempt #{} for productId={}", attempt, productId);
        }

        ProductPriceDto dto = prices.get(productId);
        if (dto == null) {
            throw new ResourceNotFoundException("Product price not found: " + productId);
        }
        return dto;
    }

    public StockAvailabilityDto getStock(String productId) {
        StockAvailabilityDto dto = stocks.get(productId);
        if (dto == null) {
            throw new ResourceNotFoundException("Stock record not found: " + productId);
        }
        return dto;
    }

    public CustomerDiscountDto getDiscount(String customerId) {
        CustomerDiscountDto dto = discounts.get(customerId);
        if (dto == null) {
            throw new ResourceNotFoundException("Customer discount not found: " + customerId);
        }
        return dto;
    }
}