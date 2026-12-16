package com.calleridentifier.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MessagesTest {

    @Test
    void fixedJiraStringsAreVerbatim() {
        assertThat(Messages.CONTACT_SAVED).isEqualTo("Contact saved");
        assertThat(Messages.DUPLICATE_NUMBER).isEqualTo("This number already exists");
    }

    @Test
    void fieldMessagesMatchApprovedWording() {
        assertThat(Messages.INVALID_NUMBER).isEqualTo("Phone number: enter a valid 10-digit number");
        assertThat(Messages.INVALID_NAME).isEqualTo("Name: enter a name");
    }

    @Test
    void apiMessagesMatchArchitecture() {
        assertThat(Messages.VALIDATION_SUMMARY).isEqualTo("Please correct the highlighted field(s)");
        assertThat(Messages.BAD_REQUEST).isEqualTo("Request body must be valid JSON");
        assertThat(Messages.UNSUPPORTED_MEDIA_TYPE).isEqualTo("Content-Type must be application/json");
        assertThat(Messages.PAYLOAD_TOO_LARGE).isEqualTo("Request is too large");
        assertThat(Messages.SERVICE_BUSY).isEqualTo("The service is busy. Please try again.");
        assertThat(Messages.INTERNAL_ERROR).isEqualTo("Unexpected error. Please try again.");
    }
}
