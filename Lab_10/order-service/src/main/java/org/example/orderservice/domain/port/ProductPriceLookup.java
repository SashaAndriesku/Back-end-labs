package org.example.orderservice.domain.port;

import org.example.contracts.dto.ProductPriceDto;

public interface ProductPriceLookup {
    ProductPriceDto lookupPrice(String productId);
}