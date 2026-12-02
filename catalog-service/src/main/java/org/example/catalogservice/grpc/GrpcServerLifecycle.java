package org.example.catalogservice.grpc;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.protobuf.services.ProtoReflectionServiceV1;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.catalogservice.config.CatalogGrpcProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "catalog.grpc.server", name = "enabled", havingValue = "true")
public class GrpcServerLifecycle implements SmartLifecycle {

    private final CatalogGrpcProperties properties;
    private final CatalogGrpcServiceImpl catalogGrpcService;
    private Server server;
    private volatile boolean running = false;

    @Override
    public void start() {
        try {
            server = NettyServerBuilder.forPort(properties.getPort())
                    .addService(catalogGrpcService)
                    .addService(ProtoReflectionServiceV1.newInstance())
                    .build()
                    .start();
            running = true;
            log.info("gRPC server started on port {}", properties.getPort());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start gRPC server on port " + properties.getPort(), e);
        }
    }

    @Override
    public void stop() {
        if (server != null) {
            log.info("Shutting down gRPC server...");
            server.shutdown();
            try {
                if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                    server.shutdownNow();
                }
            } catch (InterruptedException e) {
                server.shutdownNow();
                Thread.currentThread().interrupt();
            }
            running = false;
            log.info("gRPC server stopped");
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }
}