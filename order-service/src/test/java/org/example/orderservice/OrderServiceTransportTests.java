package org.example.orderservice;

import io.grpc.Server;
import io.grpc.Status;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import org.example.contracts.grpc.*;
import org.example.orderservice.adapter.grpc.GrpcCatalogAdapter;
import org.example.orderservice.adapter.http.HttpCatalogAdapter;
import org.example.orderservice.exception.CatalogResourceNotFoundException;
import org.example.orderservice.exception.CatalogServiceUnavailableException;
import org.example.orderservice.port.ProductPriceLookup;
import org.example.orderservice.service.OrderQuoteResponse;
import org.example.orderservice.service.OrderQuoteService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.io.IOException;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderServiceTransportTests {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(OrderServiceApplication.class);

    @Test
    void shouldLoadHttpAdapterByDefault() {
        contextRunner
                .withPropertyValues("catalog.client.transport=http")
                .run(context -> {
                    assertThat(context).hasSingleBean(HttpCatalogAdapter.class);
                    assertThat(context).doesNotHaveBean(GrpcCatalogAdapter.class);
                    assertThat(context).getBean(ProductPriceLookup.class).isInstanceOf(HttpCatalogAdapter.class);
                });
    }

    @Test
    void shouldLoadGrpcAdapterWhenConfigured() {
        contextRunner
                .withPropertyValues("catalog.client.transport=grpc")
                .run(context -> {
                    assertThat(context).hasSingleBean(GrpcCatalogAdapter.class);
                    assertThat(context).doesNotHaveBean(HttpCatalogAdapter.class);
                    assertThat(context).getBean(ProductPriceLookup.class).isInstanceOf(GrpcCatalogAdapter.class);
                });
    }

    @Test
    void shouldFailStartupOnInvalidTransport() {
        contextRunner
                .withPropertyValues("catalog.client.transport=soap")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void shouldCalculateOrderQuoteAndMapErrorsOverGrpc() throws IOException {
        int testPort = 19090;
        Server grpcServer = NettyServerBuilder.forPort(testPort)
                .addService(new StubCatalogGrpcService())
                .build()
                .start();

        try {
            contextRunner
                    .withPropertyValues(
                            "catalog.client.transport=grpc",
                            "catalog.client.grpc.host=localhost",
                            "catalog.client.grpc.port=" + testPort,
                            "catalog.client.grpc.deadline=2s"
                    )
                    .run(context -> {
                        OrderQuoteService quoteService = context.getBean(OrderQuoteService.class);

                        OrderQuoteResponse quote = quoteService.calculateQuote("PROD-1", "CUST-2", 2);
                        assertThat(quote.available()).isTrue();
                        assertThat(quote.totalPrice()).isEqualByComparingTo(new BigDecimal("2000.00"));

                        assertThatThrownBy(() -> quoteService.calculateQuote("MISSING", "CUST-2", 1))
                                .isInstanceOf(CatalogResourceNotFoundException.class);
                    });
        } finally {
            grpcServer.shutdownNow();
        }

        contextRunner
                .withPropertyValues(
                        "catalog.client.transport=grpc",
                        "catalog.client.grpc.host=localhost",
                        "catalog.client.grpc.port=" + testPort,
                        "catalog.client.grpc.deadline=500ms"
                )
                .run(context -> {
                    OrderQuoteService quoteService = context.getBean(OrderQuoteService.class);
                    assertThatThrownBy(() -> quoteService.calculateQuote("PROD-1", "CUST-2", 1))
                            .isInstanceOf(CatalogServiceUnavailableException.class);
                });
    }

    static class StubCatalogGrpcService extends CatalogGrpcServiceGrpc.CatalogGrpcServiceImplBase {
        @Override
        public void getProductPrice(ProductPriceRequest request, StreamObserver<ProductPriceResponse> responseObserver) {
            if (!"PROD-1".equals(request.getProductId())) {
                responseObserver.onError(Status.NOT_FOUND.withDescription("Not found").asRuntimeException());
                return;
            }
            responseObserver.onNext(ProductPriceResponse.newBuilder()
                    .setProductId("PROD-1")
                    .setPrice(1250.00)
                    .setCurrency("UAH")
                    .build());
            responseObserver.onCompleted();
        }

        @Override
        public void getStockAvailability(StockAvailabilityRequest request, StreamObserver<StockAvailabilityResponse> responseObserver) {
            responseObserver.onNext(StockAvailabilityResponse.newBuilder()
                    .setProductId(request.getProductId())
                    .setAvailableQuantity(10)
                    .setInStock(true)
                    .build());
            responseObserver.onCompleted();
        }

        @Override
        public void getCustomerDiscount(CustomerDiscountRequest request, StreamObserver<CustomerDiscountResponse> responseObserver) {
            responseObserver.onNext(CustomerDiscountResponse.newBuilder()
                    .setCustomerId(request.getCustomerId())
                    .setDiscountPercent(20.0)
                    .setLoyaltyTier("GOLD")
                    .build());
            responseObserver.onCompleted();
        }
    }
}