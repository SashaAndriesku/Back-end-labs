package org.example.catalogservice.grpc;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.example.catalogservice.exception.ResourceNotFoundException;
import org.example.catalogservice.exception.TemporaryCatalogFailureException;
import org.example.catalogservice.service.CatalogDataService;
import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.example.contracts.grpc.*;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CatalogGrpcServiceImpl extends CatalogGrpcServiceGrpc.CatalogGrpcServiceImplBase {

    private final CatalogDataService catalogDataService;

    @Override
    public void getProductPrice(ProductPriceRequest request, StreamObserver<ProductPriceResponse> responseObserver) {
        try {
            ProductPriceDto dto = catalogDataService.getPrice(request.getProductId());
            responseObserver.onNext(ProductPriceResponse.newBuilder()
                    .setProductId(dto.productId())
                    .setPrice(dto.price().doubleValue())
                    .setCurrency(dto.currency())
                    .build());
            responseObserver.onCompleted();
        } catch (ResourceNotFoundException ex) {
            responseObserver.onError(Status.NOT_FOUND.withDescription(ex.getMessage()).asRuntimeException());
        } catch (TemporaryCatalogFailureException ex) {
            responseObserver.onError(Status.UNAVAILABLE.withDescription(ex.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void getStockAvailability(StockAvailabilityRequest request, StreamObserver<StockAvailabilityResponse> responseObserver) {
        try {
            StockAvailabilityDto dto = catalogDataService.getStock(request.getProductId());
            responseObserver.onNext(StockAvailabilityResponse.newBuilder()
                    .setProductId(dto.productId())
                    .setAvailableQuantity(dto.availableQuantity())
                    .setInStock(dto.inStock())
                    .build());
            responseObserver.onCompleted();
        } catch (ResourceNotFoundException ex) {
            responseObserver.onError(Status.NOT_FOUND.withDescription(ex.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void getCustomerDiscount(CustomerDiscountRequest request, StreamObserver<CustomerDiscountResponse> responseObserver) {
        try {
            CustomerDiscountDto dto = catalogDataService.getDiscount(request.getCustomerId());
            responseObserver.onNext(CustomerDiscountResponse.newBuilder()
                    .setCustomerId(dto.customerId())
                    .setDiscountPercent(dto.discountPercent())
                    .setLoyaltyTier(dto.loyaltyTier())
                    .build());
            responseObserver.onCompleted();
        } catch (ResourceNotFoundException ex) {
            responseObserver.onError(Status.NOT_FOUND.withDescription(ex.getMessage()).asRuntimeException());
        }
    }
}