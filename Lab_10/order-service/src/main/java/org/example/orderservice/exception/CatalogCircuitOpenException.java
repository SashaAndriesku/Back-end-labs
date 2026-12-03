package org.example.orderservice.exception;

public class CatalogCircuitOpenException extends RuntimeException {
    public CatalogCircuitOpenException(String message, Throwable cause) {
        super(message, cause);
    }
}