package org.example.orderservice.exception;

public class CatalogResourceNotFoundException extends RuntimeException {
    public CatalogResourceNotFoundException(String message) {
        super(message);
    }
}