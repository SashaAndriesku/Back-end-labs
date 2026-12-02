package org.example.orderservice.adapter.http;

import lombok.RequiredArgsConstructor;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.example.orderservice.exception.CatalogResourceNotFoundException;
import org.example.orderservice.exception.CatalogServiceUnavailableException;
import org.example.orderservice.port.CustomerDiscountLookup;
import org.example.orderservice.port.ProductPriceLookup;
import org.example.orderservice.port.StockAvailabilityLookup;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "catalog.client", name = "transport", havingValue = "http", matchIfMissing = true)
public class HttpCatalogAdapter implements ProductPriceLookup, StockAvailabilityLookup, CustomerDiscountLookup {

    private final CatalogHttpExchangeClient httpClient;

    @Override
    public ProductPriceDto getProductPrice(String productId) {
        return execute(() -> httpClient.getProductPrice(productId), "Product price not found: " + productId);
    }

    @Override
    public StockAvailabilityDto getStockAvailability(String productId) {
        return execute(() -> httpClient.getStockAvailability(productId), "Stock record not found: " + productId);
    }

    @Override
    public CustomerDiscountDto getCustomerDiscount(String customerId) {
        return execute(() -> httpClient.getCustomerDiscount(customerId), "Customer discount not found: " + customerId);
    }

    private <T> T execute(Supplier<T> call, String notFoundMessage) {
        try {
            return call.get();
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new CatalogResourceNotFoundException(notFoundMessage);
            }
            throw new CatalogServiceUnavailableException("Catalog HTTP client error: " + ex.getStatusCode(), ex);
        } catch (RestClientException ex) {
            throw new CatalogServiceUnavailableException("Catalog HTTP service is unavailable", ex);
        }
    }
}