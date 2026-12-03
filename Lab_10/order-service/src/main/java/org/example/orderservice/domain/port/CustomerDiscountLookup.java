package org.example.orderservice.domain.port;

import org.example.contracts.dto.CustomerDiscountDto;

public interface CustomerDiscountLookup {
    CustomerDiscountDto lookupDiscount(String customerId);
}