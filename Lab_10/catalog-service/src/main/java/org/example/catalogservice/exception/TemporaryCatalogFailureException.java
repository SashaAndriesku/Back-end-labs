package org.example.catalogservice.exception;

public class TemporaryCatalogFailureException extends RuntimeException {
    public TemporaryCatalogFailureException(String message) {
        super(message);
    }
}