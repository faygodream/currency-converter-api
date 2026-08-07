package com.example.currencyconverter.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Settings of the in-memory (Caffeine) cache.
 */
@Validated
@ConfigurationProperties(prefix = "app.cache")
public record CacheProperties(

        @NotNull
        Duration ttl,

        @Positive
        long maximumSize
) {
}
