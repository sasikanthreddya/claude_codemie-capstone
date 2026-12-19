package com.calleridentifier.service;

/** Outcome of a lookup. The controller maps it with an exhaustive {@code switch}. */
public sealed interface LookupResult {

    /** A contact exists for the number. {@code name} is the name exactly as stored. */
    record Found(String name) implements LookupResult {
    }

    /** The number is valid but no contact is stored for it. */
    record NotFound() implements LookupResult {
    }

    /** The number is not a valid (normalised) 10-digit number; the repository was not called. */
    record Invalid() implements LookupResult {
    }
}
