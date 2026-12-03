package org.example.catalogservice.grpc;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "catalog.grpc.server", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
public class GrpcServerLifecycle implements SmartLifecycle {

    private final CatalogGrpcServiceImpl catalogGrpcService;

    @Value("${catalog.grpc.server.port:9090}")
    private int port;

    private Server server;
    private volatile boolean running = false;

    @Override
    public void start() {
        try {
            server = NettyServerBuilder.forPort(port)
                    .addService(catalogGrpcService)
                    .build()
                    .start();
            running = true;
            log.info("gRPC server started on port {}", port);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start gRPC server on port " + port, e);
        }
    }

    @Override
    public void stop() {
        if (server != null) {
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