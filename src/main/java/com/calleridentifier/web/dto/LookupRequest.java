package com.calleridentifier.web.dto;

/**
 * Request body of {@code POST /api/contacts/lookup}. {@code number} is typed {@code Object} for the same
 * reason as {@link SaveContactRequest}: a JSON number, array or object must never be coerced to a string;
 * the controller treats anything that is not a JSON string as missing and therefore invalid.
 */
public record LookupRequest(Object number) {
}
