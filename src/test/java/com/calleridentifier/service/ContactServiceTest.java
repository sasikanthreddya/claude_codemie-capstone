package com.calleridentifier.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.calleridentifier.repository.ContactRepository;

class ContactServiceTest {

    /** Stub repository: first insert of a number wins, like the DB UNIQUE constraint. */
    static class StubRepository implements ContactRepository {
        final Map<String, String> rows = new HashMap<>();
        final List<String> insertCalls = new ArrayList<>();

        @Override
        public InsertResult insert(String normalizedNumber, String name) {
            insertCalls.add(normalizedNumber + "|" + name);
            if (rows.containsKey(normalizedNumber)) {
                return InsertResult.DUPLICATE;
            }
            rows.put(normalizedNumber, name);
            return InsertResult.CREATED;
        }

        @Override
        public Optional<String> findNameByNumber(String normalizedNumber) {
            return Optional.ofNullable(rows.get(normalizedNumber));
        }
    }

    StubRepository repo;
    ContactService service;

    @BeforeEach
    void setUp() {
        repo = new StubRepository();
        service = new ContactService(repo);
    }

    @Test
    void validPairIsSavedWithNormalisedNumberAndStrippedName() {
        SaveResult result = service.save("+91 98765-43210", "  Asha ");
        assertThat(result).isEqualTo(new SaveResult.Saved("9876543210", "Asha"));
        assertThat(repo.rows).containsEntry("9876543210", "Asha");
    }

    @Test
    void invalidNumberOnlyReturnsInvalidWithoutWriting() {
        SaveResult result = service.save("98765abc10", "Asha");
        assertThat(result).isEqualTo(new SaveResult.Invalid(true, false));
        assertThat(repo.insertCalls).isEmpty();
    }

    @Test
    void invalidNameOnlyReturnsInvalidWithoutWriting() {
        SaveResult result = service.save("9876543210", "   ");
        assertThat(result).isEqualTo(new SaveResult.Invalid(false, true));
        assertThat(repo.insertCalls).isEmpty();
    }

    @Test
    void bothInvalidReportsBothAndNeverCallsRepository() {
        SaveResult result = service.save("", null);
        assertThat(result).isEqualTo(new SaveResult.Invalid(true, true));
        assertThat(repo.insertCalls).isEmpty();
    }

    @Test
    void sameNumberWithDifferentNameIsDuplicateAndStoredNameUnchanged() {
        service.save("9876543210", "Asha");
        SaveResult result = service.save("+91 98765 43210", "Someone Else");
        assertThat(result).isInstanceOf(SaveResult.Duplicate.class);
        assertThat(repo.rows).containsEntry("9876543210", "Asha").hasSize(1);
    }

    @Test
    void sameNumberWithSameNameIsAlsoDuplicate() {
        service.save("9876543210", "Asha");
        assertThat(service.save("9876543210", "Asha")).isInstanceOf(SaveResult.Duplicate.class);
    }

    @Test
    void numberStartingWithZeroIsAccepted() {
        assertThat(service.save("0123456789", "Asha")).isInstanceOf(SaveResult.Saved.class);
    }
}
