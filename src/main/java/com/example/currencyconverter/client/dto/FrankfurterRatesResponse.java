package com.example.currencyconverter.client.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Raw response of {@code GET https://api.frankfurter.app/latest?from=USD&to=EUR}.
 *
 * <pre>
 * {"amount":1.0,"base":"USD","date":"2025-01-01","rates":{"EUR":0.9182}}
 * </pre>
 */
public record FrankfurterRatesResponse(

        BigDecimal amount,

        String base,

        LocalDate date,

        Map<String, BigDecimal> rates
) {
}
