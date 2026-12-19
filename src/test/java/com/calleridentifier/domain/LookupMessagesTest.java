package com.calleridentifier.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LookupMessagesTest {

    @Test
    void lookupStringsAreVerbatimFromJira() {
        assertThat(Messages.LOOKUP_NOT_FOUND).isEqualTo("No name found for this number");
        assertThat(Messages.LOOKUP_INVALID_NUMBER).isEqualTo("Please enter a valid phone number");
    }

    @Test
    void lookupInvalidTextDiffersFromTheSaveFormText() {
        // Q-2: the two invalid-number texts are intentionally different and both kept.
        assertThat(Messages.LOOKUP_INVALID_NUMBER).isNotEqualTo(Messages.INVALID_NUMBER);
    }
}
