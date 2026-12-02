package org.example.orderservice.service;

import lombok.RequiredArgsConstructor;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.example.orderservice.port.CustomerDiscountLookup;
import org.example.orderservice.port.ProductPriceLookup;
import org.example.orderservice.port.StockAvailabilityLookup;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class OrderQuoteService {

    private final ProductPriceLookup priceLookup;
    private final StockAvailabilityLookup stockLookup;
    private final CustomerDiscountLookup discountLookup;

    public OrderQuoteResponse calculateQuote(String productId, String customerId, int quantity) {
        ProductPriceDto price = priceLookup.getProductPrice(productId);
        StockAvailabilityDto stock = stockLookup.getStockAvailability(productId);
        CustomerDiscountDto discount = discountLookup.getCustomerDiscount(customerId);

        boolean canFulfill = stock.inStock() && stock.availableQuantity() >= quantity;
        BigDecimal subtotal = price.price().multiply(BigDecimal.valueOf(quantity));
        BigDecimal discountMultiplier = BigDecimal.ONE.subtract(
                BigDecimal.valueOf(discount.discountPercent()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
        );
        BigDecimal total = subtotal.multiply(discountMultiplier).setScale(2, RoundingMode.HALF_UP);

        return new OrderQuoteResponse(
                productId,
                customerId,
                quantity,
                canFulfill,
                stock.availableQuantity(),
                price.price(),
                price.currency(),
                discount.discountPercent(),
                discount.loyaltyTier(),
                total
        );
    }
}