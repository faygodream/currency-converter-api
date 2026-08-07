package com.example.currencyconverter.service;

import com.example.currencyconverter.client.FrankfurterClient;
import com.example.currencyconverter.client.dto.FrankfurterRatesResponse;
import com.example.currencyconverter.exception.ExternalApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExchangeRateProviderTest {

    @Mock
    private FrankfurterClient client;

    @InjectMocks
    private ExchangeRateProvider exchangeRateProvider;

    @Test
    @DisplayName("maps the provider payload to an exchange rate")
    void mapsRateResponse() {
        LocalDate date = LocalDate.of(2025, 1, 2);
        when(client.fetchLatestRate("USD", "EUR")).thenReturn(new FrankfurterRatesResponse(
                BigDecimal.ONE, "USD", date, Map.of("EUR", new BigDecimal("0.9182"))));

        ExchangeRate rate = exchangeRateProvider.getRate("USD", "EUR");

        assertThat(rate.from()).isEqualTo("USD");
        assertThat(rate.to()).isEqualTo("EUR");
        assertThat(rate.rate()).isEqualByComparingTo("0.9182");
        assertThat(rate.date()).isEqualTo(date);
    }

    @Test
    @DisplayName("short-circuits identical currencies without calling the provider")
    void shortCircuitsIdenticalCurrencies() {
        ExchangeRate rate = exchangeRateProvider.getRate("USD", "USD");

        assertThat(rate.rate()).isEqualByComparingTo("1");
        verify(client, never()).fetchLatestRate(anyString(), anyString());
    }

    @Test
    @DisplayName("fails when the provider answers without the requested rate")
    void failsWhenRateIsMissing() {
        when(client.fetchLatestRate("USD", "EUR")).thenReturn(new FrankfurterRatesResponse(
                BigDecimal.ONE, "USD", LocalDate.now(), Map.of()));

        assertThatThrownBy(() -> exchangeRateProvider.getRate("USD", "EUR"))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("did not return a rate");
    }

    @Test
    @DisplayName("fails when the provider returns an empty currency catalogue")
    void failsOnEmptyCurrencyCatalogue() {
        when(client.fetchCurrencies()).thenReturn(Map.of());

        assertThatThrownBy(exchangeRateProvider::getSupportedCurrencies)
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("empty list of currencies");
    }

    @Test
    @DisplayName("returns the currency catalogue sorted by code")
    void returnsSortedCurrencyCatalogue() {
        when(client.fetchCurrencies()).thenReturn(Map.of(
                "USD", "United States Dollar",
                "EUR", "Euro",
                "AUD", "Australian Dollar"));

        Map<String, String> currencies = exchangeRateProvider.getSupportedCurrencies();

        assertThat(currencies).containsOnlyKeys("AUD", "EUR", "USD");
        assertThat(currencies).containsEntry("EUR", "Euro");
    }
}
