package org.example.orderservice.adapter.http;

import org.example.contracts.dto.CustomerDiscountDto;
import org.example.contracts.dto.ProductPriceDto;
import org.example.contracts.dto.StockAvailabilityDto;
import org.example.orderservice.config.CatalogClientProperties;
import org.example.orderservice.domain.port.CustomerDiscountLookup;
import org.example.orderservice.domain.port.ProductPriceLookup;
import org.example.orderservice.domain.port.StockAvailabilityLookup;
import org.example.orderservice.exception.CatalogResourceNotFoundException;
import org.example.orderservice.exception.CatalogServiceUnavailableException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.util.function.Supplier;

@Component("baseCatalogAdapter")
@ConditionalOnProperty(prefix = "catalog.client", name = "transport", havingValue = "http", matchIfMissing = true)
public class HttpCatalogAdapter implements ProductPriceLookup, StockAvailabilityLookup, CustomerDiscountLookup {

    private final CatalogHttpExchange client;

    public HttpCatalogAdapter(CatalogClientProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.getHttp().getConnectTimeout());
        requestFactory.setReadTimeout(properties.getHttp().getReadTimeout());

        RestClient restClient = RestClient.builder()
                .baseUrl(properties.getHttp().getBaseUrl())
                .requestFactory(requestFactory)
                .build();

        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build();
        this.client = factory.createClient(CatalogHttpExchange.class);
    }

    @Override
    public ProductPriceDto lookupPrice(String productId) {
        return execute(() -> client.getPrice(productId), "Product price not found: " + productId);
    }

    @Override
    public StockAvailabilityDto lookupStock(String productId) {
        return execute(() -> client.getStock(productId), "Stock record not found: " + productId);
    }

    @Override
    public CustomerDiscountDto lookupDiscount(String customerId) {
        return execute(() -> client.getDiscount(customerId), "Customer discount not found: " + customerId);
    }

    private <T> T execute(Supplier<T> call, String notFoundMessage) {
        try {
            return call.get();
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new CatalogResourceNotFoundException(notFoundMessage);
            }
            throw new CatalogServiceUnavailableException("Catalog HTTP client error: " + ex.getStatusCode(), ex);
        } catch (RestClientException ex) {
            throw new CatalogServiceUnavailableException("Catalog HTTP service unavailable", ex);
        }
    }
}