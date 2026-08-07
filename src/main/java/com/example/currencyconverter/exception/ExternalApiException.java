package com.example.currencyconverter.exception;

/**
 * Thrown when the external exchange rates provider is unavailable or answers with an unexpected response.
 */
public class ExternalApiException extends RuntimeException {

    public ExternalApiException(String message) {
        super(message);
    }

    public ExternalApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
