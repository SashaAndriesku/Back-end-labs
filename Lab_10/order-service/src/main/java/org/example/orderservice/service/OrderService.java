package org.example.orderservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.example.orderservice.domain.entity.OrderEntity;
import org.example.orderservice.domain.port.CustomerDiscountLookup;
import org.example.orderservice.domain.port.ProductPriceLookup;
import org.example.orderservice.domain.port.StockAvailabilityLookup;
import org.example.orderservice.dto.CreateOrderRequest;
import org.example.orderservice.dto.OrderQuoteResponse;
import org.example.orderservice.dto.OrderResponse;
import org.example.orderservice.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final ProductPriceLookup priceLookup;
    private final StockAvailabilityLookup stockLookup;
    private final CustomerDiscountLookup discountLookup;
    private final OrderRepository orderRepository;

    public OrderQuoteResponse calculateQuote(String productId, String customerId, int quantity) {
        ProductPriceDto price = priceLookup.lookupPrice(productId);
        StockAvailabilityDto stock = stockLookup.lookupStock(productId);
        CustomerDiscountDto discount = discountLookup.lookupDiscount(customerId);

        boolean available = stock.inStock() && stock.availableQuantity() >= quantity;
        BigDecimal subtotal = price.price().multiply(BigDecimal.valueOf(quantity));
        BigDecimal discountMultiplier = BigDecimal.ONE.subtract(
                BigDecimal.valueOf(discount.discountPercent()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
        );
        BigDecimal totalPrice = subtotal.multiply(discountMultiplier).setScale(2, RoundingMode.HALF_UP);

        return new OrderQuoteResponse(
                productId,
                customerId,
                quantity,
                available,
                stock.availableQuantity(),
                price.price(),
                price.currency(),
                discount.discountPercent(),
                discount.loyaltyTier(),
                totalPrice
        );
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        OrderQuoteResponse quote = calculateQuote(request.productId(), request.customerId(), request.quantity());
        if (!quote.available()) {
            throw new IllegalArgumentException("Insufficient stock for product: " + request.productId());
        }

        OrderEntity entity = OrderEntity.builder()
                .productId(request.productId())
                .customerId(request.customerId())
                .quantity(request.quantity())
                .totalPrice(quote.totalPrice())
                .currency(quote.currency())
                .status("CREATED")
                .createdAt(Instant.now())
                .build();

        OrderEntity saved = orderRepository.save(entity);
        log.info("Created new order id={} for customerId={}, productId={}, total={}",
                saved.getId(), saved.getCustomerId(), saved.getProductId(), saved.getTotalPrice());

        return new OrderResponse(
                saved.getId(),
                saved.getProductId(),
                saved.getCustomerId(),
                saved.getQuantity(),
                saved.getTotalPrice(),
                saved.getCurrency(),
                saved.getStatus(),
                saved.getCreatedAt()
        );
    }
}