package com.calleridentifier.service;

import org.springframework.stereotype.Service;

import com.calleridentifier.domain.PhoneNumber;
import com.calleridentifier.repository.ContactRepository;

/**
 * Read-only lookup of a stored name by phone number. Uses the same {@link PhoneNumber} rule as save so the
 * two can never diverge. No SQL, no HTTP types, and nothing is logged (the number and name are personal data).
 */
@Service
public class LookupService {

    private final ContactRepository repository;

    public LookupService(ContactRepository repository) {
        this.repository = repository;
    }

    public LookupResult lookup(String number) {
        String normalized = PhoneNumber.normalize(number);
        if (!PhoneNumber.isValidNormalized(normalized)) {
            return new LookupResult.Invalid(); // the repository is never called for invalid input
        }
        return repository.findNameByNumber(normalized)
                .<LookupResult>map(LookupResult.Found::new)
                .orElseGet(LookupResult.NotFound::new);
    }
}
