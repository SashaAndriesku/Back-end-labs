package org.example.orderservice.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;

@Data
@Component
@ConfigurationProperties(prefix = "catalog.client")
public class CatalogClientProperties {

    private String transport = "http";
    private HttpConfig http = new HttpConfig();
    private GrpcConfig grpc = new GrpcConfig();

    @PostConstruct
    public void validateTransport() {
        if (transport == null || !Set.of("http", "grpc").contains(transport.toLowerCase())) {
            throw new IllegalStateException(
                    "Invalid catalog.client.transport='" + transport + "'. Allowed values: 'http' or 'grpc'."
            );
        }
    }

    @Data
    public static class HttpConfig {
        private String baseUrl = "http://localhost:8082";
        private Duration connectTimeout = Duration.ofSeconds(2);
        private Duration readTimeout = Duration.ofSeconds(3);
    }

    @Data
    public static class GrpcConfig {
        private String host = "localhost";
        private int port = 9090;
        private Duration deadline = Duration.ofSeconds(2);
    }
}