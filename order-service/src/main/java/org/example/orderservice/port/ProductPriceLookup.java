package org.example.orderservice.port;

import org.example.contracts.dto.ProductPriceDto;

public interface ProductPriceLookup {
    ProductPriceDto getProductPrice(String productId);
}