package com.calleridentifier.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Body of a successful lookup: {@code found} plus {@code name} (when found) or {@code message} (when not
 * found). Null properties are omitted. The normalised number is deliberately not echoed.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LookupResponse(boolean found, String name, String message) {
}
