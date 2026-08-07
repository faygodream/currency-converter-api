package com.example.currencyconverter.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(name = "ConversionResponse", description = "Result of a currency conversion")
public record ConversionResponse(

        @Schema(description = "Source currency code", example = "USD")
        String from,

        @Schema(description = "Target currency code", example = "EUR")
        String to,

        @Schema(description = "Requested amount", example = "100")
        BigDecimal amount,

        @Schema(description = "Exchange rate used for the conversion", example = "0.918273")
        BigDecimal rate,

        @Schema(description = "Converted amount", example = "91.8273")
        BigDecimal result,

        @Schema(description = "Date the exchange rate was published for", example = "2025-01-01")
        LocalDate rateDate
) {
}
