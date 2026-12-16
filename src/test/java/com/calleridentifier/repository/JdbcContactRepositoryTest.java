package com.calleridentifier.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.calleridentifier.repository.ContactRepository.InsertResult;

@SpringBootTest
class JdbcContactRepositoryTest {

    @Autowired
    ContactRepository repository;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void clean() {
        jdbc.sql("DELETE FROM contacts").update();
    }

    private long count() {
        return jdbc.sql("SELECT COUNT(*) FROM contacts").query(Long.class).single();
    }

    @Test
    void insertThenFindReturnsName() {
        assertThat(repository.insert("9876543210", "Asha")).isEqualTo(InsertResult.CREATED);
        assertThat(repository.findNameByNumber("9876543210")).contains("Asha");
    }

    @Test
    void findUnknownNumberIsEmpty() {
        assertThat(repository.findNameByNumber("9000000000")).isEmpty();
    }

    @Test
    void secondInsertOfSameNumberWithSameNameIsDuplicate() {
        repository.insert("9876543210", "Asha");
        assertThat(repository.insert("9876543210", "Asha")).isEqualTo(InsertResult.DUPLICATE);
        assertThat(count()).isEqualTo(1);
    }

    @Test
    void secondInsertOfSameNumberWithDifferentNameIsDuplicateAndNameUnchanged() {
        repository.insert("9876543210", "Asha");
        assertThat(repository.insert("9876543210", "Someone Else")).isEqualTo(InsertResult.DUPLICATE);
        assertThat(repository.findNameByNumber("9876543210")).contains("Asha");
        assertThat(count()).isEqualTo(1);
    }

    @Test
    void twoNumbersMayShareAName() {
        assertThat(repository.insert("9876543210", "Asha")).isEqualTo(InsertResult.CREATED);
        assertThat(repository.insert("9876543211", "Asha")).isEqualTo(InsertResult.CREATED);
        assertThat(count()).isEqualTo(2);
    }

    @Test
    void h2UniqueViolationIsTranslatedToDuplicateKeyException() {
        // Demonstrates the framework mapping the repository relies on (assumption A-7).
        jdbc.sql("INSERT INTO contacts (phone_number, name) VALUES ('9876543210', 'Asha')").update();
        assertThatThrownBy(() ->
                jdbc.sql("INSERT INTO contacts (phone_number, name) VALUES ('9876543210', 'Other')").update())
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void checkViolationPropagatesAndIsNotReportedAsDuplicate() {
        // DR-2: bypassing the service with a 9-digit number breaks ck_contacts_phone_number.
        assertThatThrownBy(() -> repository.insert("987654321", "Asha"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .isNotInstanceOf(DuplicateKeyException.class);
        assertThat(count()).isZero();
    }

    @Test
    void emptyNameCheckViolationPropagates() {
        assertThatThrownBy(() -> repository.insert("9876543210", ""))
                .isInstanceOf(DataIntegrityViolationException.class)
                .isNotInstanceOf(DuplicateKeyException.class);
        assertThat(count()).isZero();
    }
}
