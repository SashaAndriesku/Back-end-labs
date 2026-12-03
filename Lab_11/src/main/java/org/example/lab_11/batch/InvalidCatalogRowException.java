package org.example.lab_11.batch;

public class InvalidCatalogRowException extends RuntimeException {
    public InvalidCatalogRowException(String message) {
        super(message);
    }
}