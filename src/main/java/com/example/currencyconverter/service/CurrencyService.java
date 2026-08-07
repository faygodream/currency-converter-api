package com.example.currencyconverter.service;

import com.example.currencyconverter.dto.ConversionRequest;
import com.example.currencyconverter.dto.ConversionResponse;
import com.example.currencyconverter.dto.CurrenciesResponse;
import com.example.currencyconverter.exception.CurrencyNotSupportedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Set;

/**
 * Business logic of the API: validates currency codes against the provider's catalogue
 * and performs the actual arithmetic.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CurrencyService {

    /** Scale of the converted amount. */
    static final int RESULT_SCALE = 4;

    private final ExchangeRateProvider exchangeRateProvider;

    public CurrenciesResponse getAvailableCurrencies() {
        Map<String, String> currencies = exchangeRateProvider.getSupportedCurrencies();
        return new CurrenciesResponse(
                currencies.size(),
                currencies.keySet().stream().sorted().toList(),
                currencies);
    }

    public ConversionResponse convert(ConversionRequest request) {
        String from = request.normalizedFrom();
        String to = request.normalizedTo();

        Set<String> supportedCodes = exchangeRateProvider.getSupportedCurrencies().keySet();
        requireSupported(from, supportedCodes);
        requireSupported(to, supportedCodes);

        ExchangeRate exchangeRate = exchangeRateProvider.getRate(from, to);
        BigDecimal result = request.amount()
                .multiply(exchangeRate.rate())
                .setScale(RESULT_SCALE, RoundingMode.HALF_UP);

        log.debug("Converted {} {} to {} {} (rate {})", request.amount(), from, result, to, exchangeRate.rate());

        return new ConversionResponse(
                from,
                to,
                request.amount(),
                exchangeRate.rate(),
                result,
                exchangeRate.date());
    }

    private void requireSupported(String code, Set<String> supportedCodes) {
        if (!supportedCodes.contains(code)) {
            throw new CurrencyNotSupportedException(code);
        }
    }
}
