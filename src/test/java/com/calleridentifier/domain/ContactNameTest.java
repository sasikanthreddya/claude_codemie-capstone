package com.calleridentifier.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ContactNameTest {

    @Test
    void nullIsInvalid() {
        assertThat(ContactName.validate(null).valid()).isFalse();
    }

    @Test
    void emptyIsInvalid() {
        assertThat(ContactName.validate("").valid()).isFalse();
    }

    @Test
    void spacesOnlyIsInvalid() {
        assertThat(ContactName.validate("   ").valid()).isFalse();
    }

    @Test
    void tabsAndNewlinesOnlyIsInvalid() {
        assertThat(ContactName.validate("\t\n ").valid()).isFalse();
    }

    @Test
    void validNameIsReturnedStripped() {
        ContactName.Result r = ContactName.validate("  Asha Rao \t");
        assertThat(r.valid()).isTrue();
        assertThat(r.value()).isEqualTo("Asha Rao");
    }

    @Test
    void innerWhitespaceIsKept() {
        assertThat(ContactName.validate("A   B").value()).isEqualTo("A   B");
    }

    @Test
    void emojiAndHtmlLookingTextAreKeptVerbatim() {
        assertThat(ContactName.validate("😀 <b>Asha</b> & \"co\"").value())
                .isEqualTo("😀 <b>Asha</b> & \"co\"");
    }

    @Test
    void nameAlreadyNumericOrCaseMixedIsNotChanged() {
        assertThat(ContactName.validate("aSHa 123").value()).isEqualTo("aSHa 123");
    }

    @Test
    void nonBreakingSpaceOnlyIsConsideredNonEmpty() {
        // Documented behaviour (risk R-10): NBSP is not Character.isWhitespace.
        assertThat(ContactName.validate(" ").valid()).isTrue();
    }
}
