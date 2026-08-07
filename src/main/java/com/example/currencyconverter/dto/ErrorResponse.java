package com.example.currencyconverter.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

@Schema(name = "ErrorResponse", description = "Unified error payload")
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(

        @Schema(description = "When the error happened", example = "2025-01-01T12:00:00+01:00")
        OffsetDateTime timestamp,

        @Schema(description = "HTTP status code", example = "400")
        int status,

        @Schema(description = "HTTP status reason phrase", example = "Bad Request")
        String error,

        @Schema(description = "Human readable error message", example = "Validation failed")
        String message,

        @Schema(description = "Request path", example = "/api/v1/convert")
        String path,

        @Schema(description = "Field level validation problems, if any")
        List<ValidationError> details
) {

    public static ErrorResponse of(int status, String error, String message, String path) {
        return new ErrorResponse(OffsetDateTime.now(), status, error, message, path, List.of());
    }

    @Schema(name = "ValidationError", description = "Single field validation problem")
    public record ValidationError(

            @Schema(description = "Rejected parameter name", example = "amount")
            String field,

            @Schema(description = "Rejected value", example = "-5")
            Object rejectedValue,

            @Schema(description = "Why the value was rejected", example = "must be greater than 0")
            String message
    ) {
    }
}
