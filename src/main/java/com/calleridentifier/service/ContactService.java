package com.calleridentifier.service;

import org.springframework.stereotype.Service;

import com.calleridentifier.domain.ContactName;
import com.calleridentifier.domain.PhoneNumber;
import com.calleridentifier.repository.ContactRepository;
import com.calleridentifier.repository.ContactRepository.InsertResult;

/** Orchestrates validate -> insert -> classify. No SQL and no HTTP types. */
@Service
public class ContactService {

    private final ContactRepository repository;

    public ContactService(ContactRepository repository) {
        this.repository = repository;
    }

    public SaveResult save(String number, String name) {
        String normalized = PhoneNumber.normalize(number);
        boolean numberOk = PhoneNumber.isValidNormalized(normalized);
        ContactName.Result nameResult = ContactName.validate(name);

        // Both fields are always evaluated so both errors are reported together (P-4).
        if (!numberOk || !nameResult.valid()) {
            return new SaveResult.Invalid(!numberOk, !nameResult.valid());
        }

        // The INSERT is the only existence check; duplicates are decided by the DB UNIQUE
        // constraint and are independent of the submitted name (BR-002).
        if (repository.insert(normalized, nameResult.value()) == InsertResult.DUPLICATE) {
            return new SaveResult.Duplicate();
        }
        return new SaveResult.Saved(normalized, nameResult.value());
    }
}
