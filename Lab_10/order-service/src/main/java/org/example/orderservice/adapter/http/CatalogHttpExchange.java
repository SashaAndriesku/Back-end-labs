package org.example.orderservice.adapter.http;

import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/api/catalog")
public interface CatalogHttpExchange {

    @GetExchange("/prices/{productId}")
    ProductPriceDto getPrice(@PathVariable String productId);

    @GetExchange("/stocks/{productId}")
    StockAvailabilityDto getStock(@PathVariable String productId);

    @GetExchange("/discounts/{customerId}")
    CustomerDiscountDto getDiscount(@PathVariable String customerId);
}