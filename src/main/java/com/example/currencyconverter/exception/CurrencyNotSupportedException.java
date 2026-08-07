package com.example.currencyconverter.exception;

/**
 * Thrown when the requested currency code is not supported by the exchange rates provider.
 */
public class CurrencyNotSupportedException extends RuntimeException {

    public CurrencyNotSupportedException(String currencyCode) {
        super("Currency '%s' is not supported. See GET /api/v1/currencies for the list of supported codes."
                .formatted(currencyCode));
    }
}
