package com.calleridentifier.repository;

import java.util.Optional;

/**
 * Persistence port for contacts. Insert-only by design: there is no update, merge, upsert or
 * delete, so an existing name can never be overwritten (BR-002, FR-004).
 *
 * <p>{@code findNameByNumber} is the seam CAL-2 will reuse for lookup.
 */
public interface ContactRepository {

    enum InsertResult {
        CREATED,
        DUPLICATE
    }

    /**
     * Inserts a contact. {@code normalizedNumber} must already be normalised and valid.
     *
     * <p>Only a unique-key violation (a contact with this number already exists) is reported as
     * {@link InsertResult#DUPLICATE}. Every other failure, including a violation of a different
     * constraint such as a CHECK, propagates as an exception and is never reported as a duplicate (DR-2).
     */
    InsertResult insert(String normalizedNumber, String name);

    /** Read-only lookup by normalised number. */
    Optional<String> findNameByNumber(String normalizedNumber);
}
