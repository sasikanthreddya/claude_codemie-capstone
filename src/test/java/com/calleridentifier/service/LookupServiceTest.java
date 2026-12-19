package com.calleridentifier.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.calleridentifier.repository.ContactRepository;

class LookupServiceTest {

    /** Recording stub: counts reads and fails the test if anything tries to write. */
    static class RecordingRepository implements ContactRepository {
        final Map<String, String> rows = new LinkedHashMap<>();
        final List<String> findCalls = new ArrayList<>();
        int insertCalls;

        @Override
        public InsertResult insert(String normalizedNumber, String name) {
            insertCalls++;
            rows.put(normalizedNumber, name);
            return InsertResult.CREATED;
        }

        @Override
        public Optional<String> findNameByNumber(String normalizedNumber) {
            findCalls.add(normalizedNumber);
            return Optional.ofNullable(rows.get(normalizedNumber));
        }
    }

    RecordingRepository repo;
    LookupService service;

    @BeforeEach
    void setUp() {
        repo = new RecordingRepository();
        repo.rows.put("9876543210", "Ravi Kumar");
        service = new LookupService(repo);
    }

    @ParameterizedTest(name = "searched ''{0}'' finds the stored 9876543210")
    @ValueSource(strings = {"9876543210", "+91 98765-43210", "98765 43210", "98765-43210", "+919876543210",
            "  9876543210  ", "+91 98765 43210", "+91-98765-43210"})
    void formattedVariantsOfTheStoredNumberAreFound(String searched) {
        assertThat(service.lookup(searched)).isEqualTo(new LookupResult.Found("Ravi Kumar"));
        assertThat(repo.findCalls).containsExactly("9876543210");
    }

    @Test
    void validUnknownNumberIsNotFound() {
        assertThat(service.lookup("9876543299")).isEqualTo(new LookupResult.NotFound());
        assertThat(repo.findCalls).containsExactly("9876543299");
    }

    @Test
    void nearMissDoesNotMatch() {
        assertThat(service.lookup("9876543211")).isInstanceOf(LookupResult.NotFound.class);
    }

    @Test
    void storedNameIsReturnedExactlyAsStored() {
        // BR-005: the save path trims before storing; lookup returns the stored value untouched.
        repo.rows.put("9876500001", "Asha");
        assertThat(service.lookup("9876500001")).isEqualTo(new LookupResult.Found("Asha"));
    }

    @Test
    void prefixIsStrippedOnlyOnceSoANumberStartingWith91IsFound() {
        repo.rows.put("9198765432", "Prefix Twice");
        assertThat(service.lookup("+91 9198765432")).isEqualTo(new LookupResult.Found("Prefix Twice"));
        assertThat(repo.findCalls).containsExactly("9198765432");
    }

    @ParameterizedTest(name = "number starting with {0} is searchable")
    @ValueSource(strings = {"0", "1", "2", "3", "4", "5"})
    void numbersStartingWithZeroToFiveAreSearchable(String firstDigit) {
        String number = firstDigit + "123456789";
        repo.rows.put(number, "Low Start");
        assertThat(service.lookup(number)).isEqualTo(new LookupResult.Found("Low Start"));
    }

    @ParameterizedTest(name = "invalid ''{0}'' never reaches the repository")
    @ValueSource(strings = {
            "",
            "   ",
            "\t \n",
            "98765abc10",
            "987654321",
            "98765432101",
            "919876543210",
            "+91",
            "+91+919876543210",
            "+91 12345",
            "9876 5432 10",              // NBSP is not stripped by Character.isWhitespace (Q-7)
            "98765–54321",                    // en dash is not a hyphen-minus (Q-7)
            "٩٨٧٦٥٤٣٢١٠" // Arabic-Indic digits (Q-7)
    })
    @NullSource
    void invalidInputNeverCallsTheRepository(String searched) {
        assertThat(service.lookup(searched)).isEqualTo(new LookupResult.Invalid());
        assertThat(repo.findCalls).isEmpty();
    }

    @Test
    void lookupNeverChangesStoredRows() {
        Map<String, String> before = new HashMap<>(repo.rows);

        service.lookup("9876543210");
        service.lookup("9876543299");
        service.lookup("not a number");

        assertThat(repo.rows).isEqualTo(before);
        assertThat(repo.insertCalls).isZero();
    }
}
