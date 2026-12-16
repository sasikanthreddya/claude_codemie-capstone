package com.calleridentifier.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

/** One case per row of the architecture 8.3 table, plus null-safety. */
class PhoneNumberTest {

    @ParameterizedTest(name = "[{index}] raw=''{0}'' -> normalised=''{1}'' valid={2}")
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
            "9876543210|9876543210|true",
            "+91 98765-43210|9876543210|true",
            "+919876543210|9876543210|true",
            "\"  98765 43210  \"|9876543210|true",
            "0123456789|0123456789|true",
            "98765abc10|98765abc10|false",
            "98765|98765|false",
            "98765432101|98765432101|false",
            "919876543210|919876543210|false",
            "+91||false",
            "+91+919876543210|+919876543210|false",
            "||false"
    })
    void normalisesAndValidatesPerArchitectureTable(String raw, String expectedNormalised, boolean expectedValid) {
        String normalised = PhoneNumber.normalize(raw);
        assertThat(normalised).isEqualTo(expectedNormalised == null ? "" : expectedNormalised);
        assertThat(PhoneNumber.isValidNormalized(normalised)).isEqualTo(expectedValid);
    }

    @Test
    void nullNormalisesToEmptyAndIsInvalid() {
        assertThat(PhoneNumber.normalize(null)).isEmpty();
        assertThat(PhoneNumber.isValidNormalized(null)).isFalse();
        assertThat(PhoneNumber.isValidNormalized("")).isFalse();
    }

    @Test
    void tabsAndNewlinesAreSeparators() {
        assertThat(PhoneNumber.normalize("98765\t43210\n")).isEqualTo("9876543210");
    }

    @Test
    void onlyAsciiHyphenIsStrippedNotEnDash() {
        assertThat(PhoneNumber.normalize("98765–43210")).isEqualTo("98765–43210");
        assertThat(PhoneNumber.isValidNormalized(PhoneNumber.normalize("98765–43210"))).isFalse();
    }

    @Test
    void nonAsciiDigitsAreNotValid() {
        // Arabic-Indic digits are Character.isDigit but not [0-9]
        assertThat(PhoneNumber.isValidNormalized("٩٨٧٦٥٤٣٢١٠")).isFalse();
    }

    @Test
    void nonBreakingSpaceIsNotTreatedAsWhitespace() {
        // Documented behaviour (risk R-10): NBSP is not Character.isWhitespace, so it is not stripped.
        String normalised = PhoneNumber.normalize("98765 43210");
        assertThat(normalised).isEqualTo("98765 43210");
        assertThat(PhoneNumber.isValidNormalized(normalised)).isFalse();
    }
}
