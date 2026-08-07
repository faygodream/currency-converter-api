package com.example.currencyconverter.service;

import com.example.currencyconverter.client.FrankfurterClient;
import com.example.currencyconverter.client.dto.FrankfurterRatesResponse;
import com.example.currencyconverter.config.CacheConfig;
import com.example.currencyconverter.exception.ExternalApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

/**
 * Caching layer in front of {@link FrankfurterClient}.
 *
 * <p>It is a separate bean on purpose: {@code @Cacheable} works through a Spring proxy, so calling
 * these methods from within {@link CurrencyService} (and not from inside this class) is what makes
 * the cache actually kick in.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExchangeRateProvider {

    private final FrankfurterClient client;

    /**
     * @return sorted, immutable {@code code -> name} map of the supported currencies (cached for the configured TTL)
     */
    @Cacheable(cacheNames = CacheConfig.CURRENCIES_CACHE)
    public Map<String, String> getSupportedCurrencies() {
        log.info("Cache miss: loading the list of supported currencies");
        Map<String, String> currencies = client.fetchCurrencies();
        if (currencies.isEmpty()) {
            throw new ExternalApiException("Exchange rates provider returned an empty list of currencies");
        }
        return Map.copyOf(new TreeMap<>(currencies));
    }

    /**
     * @return the latest rate of the {@code from -> to} pair (cached for the configured TTL)
     */
    @Cacheable(cacheNames = CacheConfig.RATES_CACHE, key = "#from + '->' + #to")
    public ExchangeRate getRate(String from, String to) {
        log.info("Cache miss: loading the {} -> {} exchange rate", from, to);

        if (from.equals(to)) {
            return new ExchangeRate(from, to, BigDecimal.ONE, LocalDate.now());
        }

        FrankfurterRatesResponse response = client.fetchLatestRate(from, to);
        BigDecimal rate = response.rates() == null ? null : response.rates().get(to);
        if (rate == null) {
            throw new ExternalApiException(
                    "Exchange rates provider did not return a rate for %s -> %s".formatted(from, to));
        }
        return new ExchangeRate(from, to, rate, response.date());
    }
}
