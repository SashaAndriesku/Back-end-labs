package org.example.orderservice.adapter.grpc;

import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.example.contracts.grpc.*;
import org.example.orderservice.config.CatalogClientProperties;
import org.example.orderservice.exception.CatalogResourceNotFoundException;
import org.example.orderservice.exception.CatalogServiceUnavailableException;
import org.example.orderservice.port.CustomerDiscountLookup;
import org.example.orderservice.port.ProductPriceLookup;
import org.example.orderservice.port.StockAvailabilityLookup;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
@ConditionalOnProperty(prefix = "catalog.client", name = "transport", havingValue = "grpc")
public class GrpcCatalogAdapter implements ProductPriceLookup, StockAvailabilityLookup, CustomerDiscountLookup {

    private final CatalogGrpcServiceGrpc.CatalogGrpcServiceBlockingStub blockingStub;
    private final CatalogClientProperties properties;

    public GrpcCatalogAdapter(ManagedChannel channel, CatalogClientProperties properties) {
        this.blockingStub = CatalogGrpcServiceGrpc.newBlockingStub(channel);
        this.properties = properties;
    }

    private CatalogGrpcServiceGrpc.CatalogGrpcServiceBlockingStub stubWithDeadline() {
        long deadlineMs = properties.getGrpc().getDeadline().toMillis();
        return blockingStub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public ProductPriceDto getProductPrice(String productId) {
        return execute(() -> {
            ProductPriceResponse res = stubWithDeadline().getProductPrice(
                    ProductPriceRequest.newBuilder().setProductId(productId).build()
            );
            return new ProductPriceDto(res.getProductId(), BigDecimal.valueOf(res.getPrice()), res.getCurrency());
        }, "Product price not found: " + productId);
    }

    @Override
    public StockAvailabilityDto getStockAvailability(String productId) {
        return execute(() -> {
            StockAvailabilityResponse res = stubWithDeadline().getStockAvailability(
                    StockAvailabilityRequest.newBuilder().setProductId(productId).build()
            );
            return new StockAvailabilityDto(res.getProductId(), res.getAvailableQuantity(), res.getInStock());
        }, "Stock record not found: " + productId);
    }

    @Override
    public CustomerDiscountDto getCustomerDiscount(String customerId) {
        return execute(() -> {
            CustomerDiscountResponse res = stubWithDeadline().getCustomerDiscount(
                    CustomerDiscountRequest.newBuilder().setCustomerId(customerId).build()
            );
            return new CustomerDiscountDto(res.getCustomerId(), res.getDiscountPercent(), res.getLoyaltyTier());
        }, "Customer discount not found: " + customerId);
    }

    private <T> T execute(Supplier<T> call, String notFoundMessage) {
        try {
            return call.get();
        } catch (StatusRuntimeException ex) {
            if (ex.getStatus().getCode() == Status.Code.NOT_FOUND) {
                throw new CatalogResourceNotFoundException(notFoundMessage);
            }
            throw new CatalogServiceUnavailableException(
                    "Catalog gRPC service error: " + ex.getStatus().getCode(), ex
            );
        }
    }
}