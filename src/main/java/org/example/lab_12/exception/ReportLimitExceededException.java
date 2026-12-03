package org.example.lab_12.exception;

public class ReportLimitExceededException extends RuntimeException {
    public ReportLimitExceededException(String message) {
        super(message);
    }
}