package com.example.currencyconverter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

/**
 * Query parameters of {@code GET /api/v1/convert}.
 */
@Schema(name = "ConversionRequest", description = "Conversion query parameters")
public record ConversionRequest(

        @Schema(description = "Source currency code (ISO 4217)", example = "USD", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "must not be blank")
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "must be a 3-letter currency code")
        String from,

        @Schema(description = "Target currency code (ISO 4217)", example = "EUR", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "must not be blank")
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "must be a 3-letter currency code")
        String to,

        @Schema(description = "Amount to convert, must be positive", example = "100", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "must not be null")
        @DecimalMin(value = "0", inclusive = false, message = "must be greater than 0")
        @Digits(integer = 15, fraction = 6, message = "must have at most 15 integer digits and 6 fraction digits")
        BigDecimal amount
) {

    public String normalizedFrom() {
        return from == null ? null : from.toUpperCase();
    }

    public String normalizedTo() {
        return to == null ? null : to.toUpperCase();
    }
}
