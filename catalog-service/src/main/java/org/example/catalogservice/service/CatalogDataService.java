package org.example.catalogservice.service;

import org.example.catalogservice.exception.ResourceNotFoundException;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class CatalogDataService {

    private final Map<String, ProductPriceDto> prices = Map.of(
            "PROD-1", new ProductPriceDto("PROD-1", new BigDecimal("1299.99"), "UAH"),
            "PROD-2", new ProductPriceDto("PROD-2", new BigDecimal("499.50"), "UAH"),
            "PROD-3", new ProductPriceDto("PROD-3", new BigDecimal("2500.00"), "UAH")
    );

    private final Map<String, StockAvailabilityDto> stocks = Map.of(
            "PROD-1", new StockAvailabilityDto("PROD-1", 15, true),
            "PROD-2", new StockAvailabilityDto("PROD-2", 0, false),
            "PROD-3", new StockAvailabilityDto("PROD-3", 42, true)
    );

    private final Map<String, CustomerDiscountDto> discounts = Map.of(
            "CUST-1", new CustomerDiscountDto("CUST-1", 10.0, "SILVER"),
            "CUST-2", new CustomerDiscountDto("CUST-2", 20.0, "GOLD"),
            "CUST-3", new CustomerDiscountDto("CUST-3", 0.0, "STANDARD")
    );

    public ProductPriceDto getProductPrice(String productId) {
        ProductPriceDto dto = prices.get(productId);
        if (dto == null) {
            throw new ResourceNotFoundException("Product price not found for id: " + productId);
        }
        return dto;
    }

    public StockAvailabilityDto getStockAvailability(String productId) {
        StockAvailabilityDto dto = stocks.get(productId);
        if (dto == null) {
            throw new ResourceNotFoundException("Stock record not found for product id: " + productId);
        }
        return dto;
    }

    public CustomerDiscountDto getCustomerDiscount(String customerId) {
        CustomerDiscountDto dto = discounts.get(customerId);
        if (dto == null) {
            throw new ResourceNotFoundException("Customer discount not found for id: " + customerId);
        }
        return dto;
    }
}