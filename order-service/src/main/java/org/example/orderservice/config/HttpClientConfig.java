package org.example.orderservice.config;

import org.example.orderservice.adapter.http.CatalogHttpExchangeClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
@ConditionalOnProperty(prefix = "catalog.client", name = "transport", havingValue = "http", matchIfMissing = true)
public class HttpClientConfig {

    @Bean
    public CatalogHttpExchangeClient catalogHttpExchangeClient(CatalogClientProperties properties) {
        CatalogClientProperties.HttpConfig http = properties.getHttp();

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) http.getConnectTimeout().toMillis());
        requestFactory.setReadTimeout((int) http.getReadTimeout().toMillis());

        RestClient restClient = RestClient.builder()
                .baseUrl(http.getBaseUrl())
                .requestFactory(requestFactory)
                .build();

        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build();

        return factory.createClient(CatalogHttpExchangeClient.class);
    }
}