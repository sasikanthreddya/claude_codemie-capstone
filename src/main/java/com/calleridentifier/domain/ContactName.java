package com.calleridentifier.domain;

/** Name validation (BR-004): a name is valid iff it is non-empty after stripping whitespace. */
public final class ContactName {

    private ContactName() {
    }

    /** Result of validating a raw name. {@code value} is the stripped name when valid, otherwise {@code null}. */
    public record Result(boolean valid, String value) {
    }

    /**
     * {@code null} is invalid; otherwise the name is stripped ({@link String#strip()}, i.e.
     * {@link Character#isWhitespace(int)}; a non-breaking space is not whitespace under that
     * definition) and is valid iff the result is non-empty. No other rule: no length, character or
     * case restriction, no case folding, no Unicode normalisation.
     */
    public static Result validate(String raw) {
        if (raw == null) {
            return new Result(false, null);
        }
        String stripped = raw.strip();
        if (stripped.isEmpty()) {
            return new Result(false, null);
        }
        return new Result(true, stripped);
    }
}
