package com.example.currencyconverter.client;

import com.example.currencyconverter.client.dto.FrankfurterRatesResponse;
import com.example.currencyconverter.exception.ExternalApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Thin HTTP client over the public Frankfurter exchange rates API.
 * Knows nothing about caching or business rules — it only talks HTTP and maps failures
 * to {@link ExternalApiException}.
 */
@Slf4j
@Component
public class FrankfurterClient {

    private final WebClient webClient;

    public FrankfurterClient(@Qualifier("frankfurterWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    /**
     * @return currency code to currency name mapping, e.g. {@code {"USD": "United States Dollar"}}
     */
    public Map<String, String> fetchCurrencies() {
        log.debug("Fetching supported currencies from the external API");
        return execute(
                webClient.get()
                        .uri("/currencies")
                        .retrieve()
                        .onStatus(HttpStatusCode::isError, this::toExternalApiError)
                        .bodyToMono(new ParameterizedTypeReference<Map<String, String>>() {
                        }),
                "unable to fetch the list of currencies");
    }

    /**
     * @return the latest exchange rate of the {@code from -> to} currency pair
     */
    public FrankfurterRatesResponse fetchLatestRate(String from, String to) {
        log.debug("Fetching the latest {} -> {} rate from the external API", from, to);
        return execute(
                webClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/latest")
                                .queryParam("from", from)
                                .queryParam("to", to)
                                .build())
                        .retrieve()
                        .onStatus(HttpStatusCode::isError, this::toExternalApiError)
                        .bodyToMono(FrankfurterRatesResponse.class),
                "unable to fetch the %s -> %s exchange rate".formatted(from, to));
    }

    private <T> T execute(Mono<T> call, String errorContext) {
        try {
            T body = call.block();
            if (body == null) {
                throw new ExternalApiException("Exchange rates provider returned an empty body: " + errorContext);
            }
            return body;
        } catch (ExternalApiException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("Call to the exchange rates provider failed: {}", errorContext, e);
            throw new ExternalApiException(
                    "Exchange rates provider is unavailable: " + errorContext, e);
        }
    }

    private Mono<Throwable> toExternalApiError(ClientResponse response) {
        return response.bodyToMono(String.class)
                .defaultIfEmpty("")
                .map(body -> new ExternalApiException(
                        "Exchange rates provider responded with status %s%s".formatted(
                                response.statusCode().value(),
                                body.isBlank() ? "" : ": " + body.strip())));
    }
}
