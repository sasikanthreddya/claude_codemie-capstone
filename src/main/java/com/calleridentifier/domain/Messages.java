package com.calleridentifier.domain;

/** The only home of user-facing strings. The first two are fixed verbatim by Jira (AC1/AC2). */
public final class Messages {

    public static final String CONTACT_SAVED = "Contact saved";
    public static final String DUPLICATE_NUMBER = "This number already exists";

    public static final String INVALID_NUMBER = "Phone number: enter a valid 10-digit number";
    public static final String INVALID_NAME = "Name: enter a name";

    // CAL-2 lookup: fixed verbatim by Jira AC-2 / AC-3 (the invalid-number text differs from the Save form's on purpose).
    public static final String LOOKUP_NOT_FOUND = "No name found for this number";
    public static final String LOOKUP_INVALID_NUMBER = "Please enter a valid phone number";

    public static final String VALIDATION_SUMMARY = "Please correct the highlighted field(s)";
    public static final String BAD_REQUEST = "Request body must be valid JSON";
    public static final String UNSUPPORTED_MEDIA_TYPE = "Content-Type must be application/json";
    public static final String PAYLOAD_TOO_LARGE = "Request is too large";
    public static final String SERVICE_BUSY = "The service is busy. Please try again.";
    public static final String INTERNAL_ERROR = "Unexpected error. Please try again.";

    private Messages() {
    }
}
