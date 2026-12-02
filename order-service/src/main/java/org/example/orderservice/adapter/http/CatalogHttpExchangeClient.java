package org.example.orderservice.adapter.http;

import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/api/catalog")
public interface CatalogHttpExchangeClient {

    @GetExchange("/prices/{productId}")
    ProductPriceDto getProductPrice(@PathVariable String productId);

    @GetExchange("/stocks/{productId}")
    StockAvailabilityDto getStockAvailability(@PathVariable String productId);

    @GetExchange("/discounts/{customerId}")
    CustomerDiscountDto getCustomerDiscount(@PathVariable String customerId);
}