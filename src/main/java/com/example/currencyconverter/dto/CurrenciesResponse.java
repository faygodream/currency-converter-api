package com.example.currencyconverter.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

@Schema(name = "CurrenciesResponse", description = "Supported currencies")
public record CurrenciesResponse(

        @Schema(description = "Number of supported currencies", example = "31")
        int count,

        @Schema(description = "Sorted list of supported currency codes", example = "[\"AUD\", \"BGN\", \"USD\"]")
        List<String> codes,

        @Schema(description = "Currency code to full name mapping",
                example = "{\"USD\": \"United States Dollar\", \"EUR\": \"Euro\"}")
        Map<String, String> currencies
) {
}
