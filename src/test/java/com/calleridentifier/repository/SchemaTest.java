package com.calleridentifier.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;

@SpringBootTest
class SchemaTest {

    @Autowired
    JdbcClient jdbc;

    @Autowired
    DataSource dataSource;

    @BeforeEach
    void clean() {
        jdbc.sql("DELETE FROM contacts").update();
    }

    private void insert(String number, String name) {
        jdbc.sql("INSERT INTO contacts (phone_number, name) VALUES (:n, :name)")
                .param("n", number).param("name", name).update();
    }

    private long count() {
        return jdbc.sql("SELECT COUNT(*) FROM contacts").query(Long.class).single();
    }

    @Test
    void ddlIsIdempotent() {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
        populator.execute(dataSource);
        populator.execute(dataSource);
        assertThat(count()).isZero();
    }

    @Test
    void uniqueConstraintRejectsSecondIdenticalNumber() {
        insert("9876543210", "Asha");
        assertThatThrownBy(() -> insert("9876543210", "Someone Else"))
                .isInstanceOf(DuplicateKeyException.class);
        assertThat(count()).isEqualTo(1);
    }

    @Test
    void checkRejectsNumbersThatAreNotTenDigits() {
        for (String bad : new String[] {"987654321", "98765432101", "98765abc10", "", "+919876543"}) {
            assertThatThrownBy(() -> insert(bad, "Asha"))
                    .as("number '%s'", bad)
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .isNotInstanceOf(DuplicateKeyException.class);
        }
        assertThat(count()).isZero();
    }

    @Test
    void checkRejectsEmptyName() {
        assertThatThrownBy(() -> insert("9876543210", ""))
                .isInstanceOf(DataIntegrityViolationException.class)
                .isNotInstanceOf(DuplicateKeyException.class);
        assertThat(count()).isZero();
    }

    @Test
    void numberStartingWithZeroAndSharedNamesAreAllowed() {
        insert("0123456789", "Asha");
        insert("9876543210", "Asha");
        assertThat(count()).isEqualTo(2);
    }
}
