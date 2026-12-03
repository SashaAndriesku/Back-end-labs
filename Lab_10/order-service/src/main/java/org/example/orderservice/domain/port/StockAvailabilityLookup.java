package org.example.orderservice.domain.port;

import org.example.contracts.dto.StockAvailabilityDto;

public interface StockAvailabilityLookup {
    StockAvailabilityDto lookupStock(String productId);
}