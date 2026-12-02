package org.example.orderservice.port;

import org.example.contracts.dto.CustomerDiscountDto;

public interface CustomerDiscountLookup {
    CustomerDiscountDto getCustomerDiscount(String customerId);
}