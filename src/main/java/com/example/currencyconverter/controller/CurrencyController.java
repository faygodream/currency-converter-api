package com.example.currencyconverter.controller;

import com.example.currencyconverter.dto.ConversionRequest;
import com.example.currencyconverter.dto.ConversionResponse;
import com.example.currencyconverter.dto.CurrenciesResponse;
import com.example.currencyconverter.dto.ErrorResponse;
import com.example.currencyconverter.service.CurrencyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Currencies", description = "Currency catalogue and conversion")
public class CurrencyController {

    private final CurrencyService currencyService;

    @GetMapping("/currencies")
    @Operation(summary = "List supported currencies",
            description = "Returns every currency code supported by the exchange rates provider. Cached for 1 hour.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of supported currencies"),
            @ApiResponse(responseCode = "503", description = "Exchange rates provider is unavailable",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CurrenciesResponse> getCurrencies() {
        return ResponseEntity.ok(currencyService.getAvailableCurrencies());
    }

    @GetMapping("/convert")
    @Operation(summary = "Convert an amount between two currencies",
            description = "Converts `amount` from one currency to another using the latest published rate. "
                    + "Rates are cached for 1 hour.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Conversion result"),
            @ApiResponse(responseCode = "400", description = "Invalid or unsupported parameters",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Exchange rates provider is unavailable",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ConversionResponse> convert(@ParameterObject @Valid ConversionRequest request) {
        return ResponseEntity.ok(currencyService.convert(request));
    }
}
