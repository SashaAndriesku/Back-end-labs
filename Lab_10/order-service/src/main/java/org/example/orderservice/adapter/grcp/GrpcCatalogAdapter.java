package org.example.orderservice.adapter.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.example.contracts.grpc.*;
import org.example.orderservice.config.CatalogClientProperties;
import org.example.orderservice.domain.port.CustomerDiscountLookup;
import org.example.orderservice.domain.port.ProductPriceLookup;
import org.example.orderservice.domain.port.StockAvailabilityLookup;
import org.example.orderservice.exception.CatalogResourceNotFoundException;
import org.example.orderservice.exception.CatalogServiceUnavailableException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component("baseCatalogAdapter")
@ConditionalOnProperty(prefix = "catalog.client", name = "transport", havingValue = "grpc")
public class GrpcCatalogAdapter implements ProductPriceLookup, StockAvailabilityLookup, CustomerDiscountLookup {

    private final ManagedChannel channel;
    private final CatalogGrpcServiceGrpc.CatalogGrpcServiceBlockingStub stub;
    private final long deadlineMillis;

    public GrpcCatalogAdapter(CatalogClientProperties properties) {
        this.channel = ManagedChannelBuilder
                .forAddress(properties.getGrpc().getHost(), properties.getGrpc().getPort())
                .usePlaintext()
                .build();
        this.stub = CatalogGrpcServiceGrpc.newBlockingStub(channel);
        this.deadlineMillis = properties.getGrpc().getDeadline().toMillis();
    }

    @Override
    public ProductPriceDto lookupPrice(String productId) {
        return execute(() -> {
            ProductPriceResponse resp = stub.withDeadlineAfter(deadlineMillis, TimeUnit.MILLISECONDS)
                    .getProductPrice(ProductPriceRequest.newBuilder().setProductId(productId).build());
            return new ProductPriceDto(resp.getProductId(), BigDecimal.valueOf(resp.getPrice()), resp.getCurrency());
        }, "Product price not found: " + productId);
    }

    @Override
    public StockAvailabilityDto lookupStock(String productId) {
        return execute(() -> {
            StockAvailabilityResponse resp = stub.withDeadlineAfter(deadlineMillis, TimeUnit.MILLISECONDS)
                    .getStockAvailability(StockAvailabilityRequest.newBuilder().setProductId(productId).build());
            return new StockAvailabilityDto(resp.getProductId(), resp.getAvailableQuantity(), resp.getInStock());
        }, "Stock record not found: " + productId);
    }

    @Override
    public CustomerDiscountDto lookupDiscount(String customerId) {
        return execute(() -> {
            CustomerDiscountResponse resp = stub.withDeadlineAfter(deadlineMillis, TimeUnit.MILLISECONDS)
                    .getCustomerDiscount(CustomerDiscountRequest.newBuilder().setCustomerId(customerId).build());
            return new CustomerDiscountDto(resp.getCustomerId(), resp.getDiscountPercent(), resp.getLoyaltyTier());
        }, "Customer discount not found: " + customerId);
    }

    private <T> T execute(Supplier<T> call, String notFoundMessage) {
        try {
            return call.get();
        } catch (StatusRuntimeException ex) {
            if (ex.getStatus().getCode() == Status.Code.NOT_FOUND) {
                throw new CatalogResourceNotFoundException(notFoundMessage);
            }
            throw new CatalogServiceUnavailableException("Catalog gRPC service error: " + ex.getStatus().getCode(), ex);
        }
    }

    @PreDestroy
    public void shutdown() {
        channel.shutdown();
    }
}