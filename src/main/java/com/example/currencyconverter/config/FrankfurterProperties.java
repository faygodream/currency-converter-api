package com.example.currencyconverter.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Settings of the external exchange rates provider (https://api.frankfurter.app).
 */
@Validated
@ConfigurationProperties(prefix = "external.frankfurter")
public record FrankfurterProperties(

        @NotBlank
        String baseUrl,

        @NotNull
        Duration connectTimeout,

        @NotNull
        Duration readTimeout
) {
}
