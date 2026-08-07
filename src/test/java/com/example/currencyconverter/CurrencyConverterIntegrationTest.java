package com.example.currencyconverter;

import com.example.currencyconverter.client.FrankfurterClient;
import com.example.currencyconverter.client.dto.FrankfurterRatesResponse;
import com.example.currencyconverter.exception.ExternalApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.cache.CacheManager;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end test of the HTTP layer with the external provider stubbed out:
 * routing, validation, JSON payloads, error handling and caching are exercised together.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CurrencyConverterIntegrationTest {

    private static final LocalDate RATE_DATE = LocalDate.of(2025, 1, 2);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CacheManager cacheManager;

    @MockBean
    private FrankfurterClient frankfurterClient;

    @BeforeEach
    void setUp() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());

        when(frankfurterClient.fetchCurrencies()).thenReturn(Map.of(
                "USD", "United States Dollar",
                "EUR", "Euro",
                "GBP", "British Pound"));
        when(frankfurterClient.fetchLatestRate("USD", "EUR")).thenReturn(new FrankfurterRatesResponse(
                BigDecimal.ONE, "USD", RATE_DATE, Map.of("EUR", new BigDecimal("0.9182"))));
    }

    @Test
    @DisplayName("GET /api/v1/currencies returns the currency catalogue")
    void returnsCurrencies() throws Exception {
        mockMvc.perform(get("/api/v1/currencies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(jsonPath("$.codes[0]").value("EUR"))
                .andExpect(jsonPath("$.codes", org.hamcrest.Matchers.hasSize(3)))
                .andExpect(jsonPath("$.currencies.USD").value("United States Dollar"));
    }

    @Test
    @DisplayName("GET /api/v1/convert converts the amount")
    void convertsAmount() throws Exception {
        mockMvc.perform(get("/api/v1/convert")
                        .param("from", "usd")
                        .param("to", "eur")
                        .param("amount", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("USD"))
                .andExpect(jsonPath("$.to").value("EUR"))
                .andExpect(jsonPath("$.amount").value(100))
                .andExpect(jsonPath("$.rate").value(0.9182))
                .andExpect(jsonPath("$.result").value(91.8200))
                .andExpect(jsonPath("$.rateDate").value("2025-01-02"));
    }

    @Test
    @DisplayName("repeated calls are served from the cache")
    void cachesCurrenciesAndRates() throws Exception {
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(get("/api/v1/convert")
                            .param("from", "USD")
                            .param("to", "EUR")
                            .param("amount", "1"))
                    .andExpect(status().isOk());
        }

        verify(frankfurterClient, times(1)).fetchCurrencies();
        verify(frankfurterClient, times(1)).fetchLatestRate("USD", "EUR");
    }

    @Test
    @DisplayName("rejects a negative amount with a 400 and field details")
    void rejectsNegativeAmount() throws Exception {
        mockMvc.perform(get("/api/v1/convert")
                        .param("from", "USD")
                        .param("to", "EUR")
                        .param("amount", "-100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value("/api/v1/convert"))
                .andExpect(jsonPath("$.details[0].field").value("amount"))
                .andExpect(jsonPath("$.details[0].message").value(containsString("greater than 0")));
    }

    @Test
    @DisplayName("rejects a malformed currency code with a 400")
    void rejectsMalformedCurrencyCode() throws Exception {
        mockMvc.perform(get("/api/v1/convert")
                        .param("from", "US")
                        .param("to", "EUR")
                        .param("amount", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("from"))
                .andExpect(jsonPath("$.details[0].message").value(containsString("3-letter")));
    }

    @Test
    @DisplayName("rejects a missing amount with a 400")
    void rejectsMissingAmount() throws Exception {
        mockMvc.perform(get("/api/v1/convert")
                        .param("from", "USD")
                        .param("to", "EUR"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("amount"));
    }

    @Test
    @DisplayName("rejects a non numeric amount with a readable message")
    void rejectsNonNumericAmount() throws Exception {
        mockMvc.perform(get("/api/v1/convert")
                        .param("from", "USD")
                        .param("to", "EUR")
                        .param("amount", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("amount"))
                .andExpect(jsonPath("$.details[0].message").value("has an invalid format"));
    }

    @Test
    @DisplayName("rejects an unsupported currency with a 400")
    void rejectsUnsupportedCurrency() throws Exception {
        mockMvc.perform(get("/api/v1/convert")
                        .param("from", "USD")
                        .param("to", "XYZ")
                        .param("amount", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("XYZ")));
    }

    @Test
    @DisplayName("answers 503 when the external provider is down")
    void returnsServiceUnavailableWhenProviderIsDown() throws Exception {
        when(frankfurterClient.fetchCurrencies())
                .thenThrow(new ExternalApiException("Exchange rates provider is unavailable"));

        mockMvc.perform(get("/api/v1/currencies"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value(containsString("unavailable")));
    }

    @Test
    @DisplayName("exposes the OpenAPI description")
    void exposesOpenApiDocs() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Currency Converter API"))
                .andExpect(jsonPath("$.paths['/api/v1/convert']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/currencies']").exists());
    }

    @Test
    @DisplayName("never calls the provider for invalid input")
    void doesNotCallProviderForInvalidInput() throws Exception {
        mockMvc.perform(get("/api/v1/convert")
                        .param("from", "USD")
                        .param("to", "EUR")
                        .param("amount", "0"))
                .andExpect(status().isBadRequest());

        verify(frankfurterClient, times(0)).fetchLatestRate(anyString(), anyString());
    }
}
