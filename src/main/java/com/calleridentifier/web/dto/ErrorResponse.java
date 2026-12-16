package com.calleridentifier.web.dto;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Error body: {@code code} and {@code message}, plus per-field {@code errors} for validation failures only. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String code, String message, Map<String, String> errors) {

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, null);
    }
}
