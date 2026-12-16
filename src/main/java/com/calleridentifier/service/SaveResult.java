package com.calleridentifier.service;

/** Outcome of a save attempt. The controller maps it with an exhaustive {@code switch}. */
public sealed interface SaveResult {

    /** Contact stored. {@code number} is the normalised 10-digit number, {@code name} the stripped name. */
    record Saved(String number, String name) implements SaveResult {
    }

    /** At least one field was invalid; nothing was written. The flags say which field(s) to fix. */
    record Invalid(boolean numberInvalid, boolean nameInvalid) implements SaveResult {
    }

    /** The normalised number already exists; nothing was written or changed. */
    record Duplicate() implements SaveResult {
    }
}
