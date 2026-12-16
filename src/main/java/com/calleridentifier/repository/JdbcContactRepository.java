package com.calleridentifier.repository;

import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The only class in the codebase that contains SQL. All values are bound parameters. */
@Repository
public class JdbcContactRepository implements ContactRepository {

    private final JdbcClient jdbc;

    public JdbcContactRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public InsertResult insert(String normalizedNumber, String name) {
        try {
            jdbc.sql("INSERT INTO contacts (phone_number, name) VALUES (:number, :name)")
                    .param("number", normalizedNumber)
                    .param("name", name)
                    .update();
            return InsertResult.CREATED;
        } catch (DuplicateKeyException e) {
            // Spring translates H2 error 23505 (unique violation) to DuplicateKeyException.
            // Only this exception means "number already exists". Any other exception, including a
            // CHECK violation (DataIntegrityViolationException, SQLSTATE 23513), is deliberately
            // NOT caught here and propagates to GlobalExceptionHandler (DR-2).
            return InsertResult.DUPLICATE;
        }
    }

    @Override
    public Optional<String> findNameByNumber(String normalizedNumber) {
        return jdbc.sql("SELECT name FROM contacts WHERE phone_number = :number")
                .param("number", normalizedNumber)
                .query(String.class)
                .optional();
    }
}
