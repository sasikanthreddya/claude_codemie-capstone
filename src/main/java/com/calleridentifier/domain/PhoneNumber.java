package com.calleridentifier.domain;

/**
 * Single definition of "normalised phone number", shared by save (CAL-3) and, later, lookup (CAL-2)
 * so the two can never diverge. Pure functions; no Spring, SQL or HTTP.
 *
 * <p>Order is significant: separators first, then the {@code +91} prefix, then the digit test.
 */
public final class PhoneNumber {

    private static final String COUNTRY_PREFIX = "+91";

    private PhoneNumber() {
    }

    /**
     * Removes every whitespace character ({@link Character#isWhitespace(char)}) and every ASCII
     * hyphen-minus, then strips a leading {@code +91} exactly once. {@code null} becomes {@code ""}.
     * The result is not necessarily valid; see {@link #isValidNormalized(String)}.
     */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (!Character.isWhitespace(c) && c != '-') {
                sb.append(c);
            }
        }
        String s = sb.toString();
        if (s.startsWith(COUNTRY_PREFIX)) {
            s = s.substring(COUNTRY_PREFIX.length());
        }
        return s;
    }

    /** True iff the (already normalised) value is exactly 10 ASCII digits. Any first digit is allowed (BR-003). */
    public static boolean isValidNormalized(String normalized) {
        if (normalized == null || normalized.length() != 10) {
            return false;
        }
        for (int i = 0; i < 10; i++) {
            char c = normalized.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }
}
