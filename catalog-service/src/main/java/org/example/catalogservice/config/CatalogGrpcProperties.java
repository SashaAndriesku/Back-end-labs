package org.example.catalogservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "catalog.grpc.server")
public class CatalogGrpcProperties {
    private boolean enabled = false;
    private int port = 9090;
}