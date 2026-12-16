package com.calleridentifier.web.dto;

/**
 * Request body of {@code POST /api/contacts}. Fields are deliberately typed {@code Object} so the JSON
 * mapper never coerces a non-string value (for example a JSON number) into a string; the controller
 * treats anything that is not a JSON string as missing and therefore invalid (risk R-6).
 */
public record SaveContactRequest(Object number, Object name) {
}
