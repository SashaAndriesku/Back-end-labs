package org.example.orderservice.port;

import org.example.contracts.dto.StockAvailabilityDto;

public interface StockAvailabilityLookup {
    StockAvailabilityDto getStockAvailability(String productId);
}