package com.example.currencyconverter.service;

import com.example.currencyconverter.dto.ConversionRequest;
import com.example.currencyconverter.dto.ConversionResponse;
import com.example.currencyconverter.dto.CurrenciesResponse;
import com.example.currencyconverter.exception.CurrencyNotSupportedException;
import com.example.currencyconverter.exception.ExternalApiException;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrencyServiceTest {

    private static final LocalDate RATE_DATE = LocalDate.of(2025, 1, 2);

    @Mock
    private ExchangeRateProvider exchangeRateProvider;

    @InjectMocks
    private CurrencyService currencyService;

    @BeforeEach
    void setUp() {
        lenient().when(exchangeRateProvider.getSupportedCurrencies()).thenReturn(Map.of(
                "USD", "United States Dollar",
                "EUR", "Euro",
                "PLN", "Polish Zloty"));
    }

    @Test
    @DisplayName("returns the sorted catalogue of supported currencies")
    void returnsSupportedCurrencies() {
        CurrenciesResponse response = currencyService.getAvailableCurrencies();

        assertThat(response.count()).isEqualTo(3);
        assertThat(response.codes()).containsExactly("EUR", "PLN", "USD");
        assertThat(response.currencies()).containsEntry("USD", "United States Dollar");
    }

    @Test
    @DisplayName("multiplies the amount by the rate and rounds the result")
    void convertsAmount() {
        when(exchangeRateProvider.getRate("USD", "EUR"))
                .thenReturn(new ExchangeRate("USD", "EUR", new BigDecimal("0.918273"), RATE_DATE));

        ConversionResponse response = currencyService.convert(
                new ConversionRequest("USD", "EUR", new BigDecimal("100")));

        assertThat(response.from()).isEqualTo("USD");
        assertThat(response.to()).isEqualTo("EUR");
        assertThat(response.amount()).isEqualByComparingTo("100");
        assertThat(response.rate()).isEqualByComparingTo("0.918273");
        assertThat(response.result()).isEqualByComparingTo("91.8273");
        assertThat(response.result().scale()).isEqualTo(4);
        assertThat(response.rateDate()).isEqualTo(RATE_DATE);
    }

    @Test
    @DisplayName("rounds half up to 4 decimal places")
    void roundsResultHalfUp() {
        when(exchangeRateProvider.getRate("USD", "PLN"))
                .thenReturn(new ExchangeRate("USD", "PLN", new BigDecimal("4.12345"), RATE_DATE));

        ConversionResponse response = currencyService.convert(
                new ConversionRequest("USD", "PLN", BigDecimal.ONE));

        // 1 * 4.12345 -> the trailing 5 is rounded up
        assertThat(response.result()).isEqualByComparingTo("4.1235");
    }

    @Test
    @DisplayName("normalizes lower case currency codes")
    void normalizesCurrencyCodesToUpperCase() {
        when(exchangeRateProvider.getRate("USD", "EUR"))
                .thenReturn(new ExchangeRate("USD", "EUR", new BigDecimal("0.9"), RATE_DATE));

        ConversionResponse response = currencyService.convert(
                new ConversionRequest("usd", "eur", new BigDecimal("10")));

        assertThat(response.from()).isEqualTo("USD");
        assertThat(response.to()).isEqualTo("EUR");
        assertThat(response.result()).isEqualByComparingTo("9");
        verify(exchangeRateProvider).getRate("USD", "EUR");
    }

    @Test
    @DisplayName("rejects an unsupported source currency before calling the provider")
    void rejectsUnsupportedSourceCurrency() {
        assertThatThrownBy(() -> currencyService.convert(
                new ConversionRequest("XXX", "EUR", BigDecimal.TEN)))
                .isInstanceOf(CurrencyNotSupportedException.class)
                .hasMessageContaining("XXX");

        verify(exchangeRateProvider, never()).getRate(anyString(), anyString());
    }

    @Test
    @DisplayName("rejects an unsupported target currency")
    void rejectsUnsupportedTargetCurrency() {
        assertThatThrownBy(() -> currencyService.convert(
                new ConversionRequest("USD", "ZZZ", BigDecimal.TEN)))
                .isInstanceOf(CurrencyNotSupportedException.class)
                .hasMessageContaining("ZZZ");
    }

    @Test
    @DisplayName("propagates provider outages")
    void propagatesExternalApiFailures() {
        when(exchangeRateProvider.getRate("USD", "EUR"))
                .thenThrow(new ExternalApiException("provider is down"));

        assertThatThrownBy(() -> currencyService.convert(
                new ConversionRequest("USD", "EUR", BigDecimal.ONE)))
                .isInstanceOf(ExternalApiException.class)
                .hasMessageContaining("provider is down");
    }

    @Test
    @DisplayName("does not touch the provider when the currency catalogue lookup fails")
    void propagatesCatalogueFailures() {
        when(exchangeRateProvider.getSupportedCurrencies())
                .thenThrow(new ExternalApiException("provider is down"));

        assertThatThrownBy(currencyService::getAvailableCurrencies)
                .isInstanceOf(ExternalApiException.class);
    }

    @Test
    @DisplayName("converts a currency into itself with rate 1")
    void convertsSameCurrency() {
        when(exchangeRateProvider.getRate("EUR", "EUR"))
                .thenReturn(new ExchangeRate("EUR", "EUR", BigDecimal.ONE, RATE_DATE));

        ConversionResponse response = currencyService.convert(
                new ConversionRequest("EUR", "EUR", new BigDecimal("42.5")));

        assertThat(response.rate()).isEqualByComparingTo("1");
        assertThat(response.result()).isEqualByComparingTo("42.5");
    }
}
