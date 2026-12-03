package org.example.orderservice.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Data
@Configuration
@ConfigurationProperties(prefix = "catalog.client")
public class CatalogClientProperties {

    private String transport = "http";
    private HttpProperties http = new HttpProperties();
    private GrpcProperties grpc = new GrpcProperties();

    @Data
    public static class HttpProperties {
        private String baseUrl = "http://localhost:8082";
        private Duration connectTimeout = Duration.ofSeconds(1);
        private Duration readTimeout = Duration.ofSeconds(2);
    }

    @Data
    public static class GrpcProperties {
        private String host = "localhost";
        private int port = 9090;
        private Duration deadline = Duration.ofSeconds(2);
    }

    @PostConstruct
    public void validate() {
        if (!"http".equalsIgnoreCase(transport) && !"grpc".equalsIgnoreCase(transport)) {
            throw new IllegalStateException("Invalid catalog.client.transport: " + transport + ". Must be 'http' or 'grpc'");
        }
    }
}