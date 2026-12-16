package com.calleridentifier.web;

import static com.calleridentifier.web.ApiTestSupport.contactJson;
import static com.calleridentifier.web.ApiTestSupport.postJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.calleridentifier.repository.ContactRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * DR-2: a non-unique constraint violation (for example CHECK, SQLSTATE 23513) must not be reported as a
 * duplicate; it becomes a generic 500 with no database text, and nothing request-derived is logged.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    private static final String LEAKY_DB_TEXT =
            "Check constraint violation: CK_CONTACTS_PHONE_NUMBER; SQL [INSERT INTO contacts] value 9876543210 SecretDbText";

    @Value("${local.server.port}")
    int port;

    @MockitoBean
    ContactRepository repository;

    private final ObjectMapper mapper = JsonMapper.builder().build();

    @Test
    void nonUniqueConstraintViolationIsGeneric500NotDuplicateAndLeaksNothing(CapturedOutput output) throws Exception {
        when(repository.insert(anyString(), anyString()))
                .thenThrow(new DataIntegrityViolationException(LEAKY_DB_TEXT));

        HttpResponse<String> r = postJson(port, contactJson("9876543210", "UniqueNameForLogCheck"));

        assertThat(r.statusCode()).isEqualTo(500);
        JsonNode body = mapper.readTree(r.body());
        assertThat(body.get("code").asString()).isEqualTo("INTERNAL_ERROR");
        assertThat(body.get("message").asString()).isEqualTo("Unexpected error. Please try again.");
        assertThat(r.body()).doesNotContain("SecretDbText").doesNotContain("9876543210")
                .doesNotContain("Check constraint").doesNotContain("at com.");
        assertThat(r.body()).doesNotContain("DUPLICATE");

        // Logged server-side, but without the exception message (which can carry request values).
        assertThat(output.getAll()).contains("Unexpected error");
        assertThat(output.getAll()).doesNotContain("SecretDbText").doesNotContain("UniqueNameForLogCheck")
                .doesNotContain("9876543210");
    }

    @Test
    void lockTimeoutGives503NotFalseDuplicate() throws Exception {
        when(repository.insert(anyString(), anyString()))
                .thenThrow(new CannotAcquireLockException("Timeout trying to lock table"));

        HttpResponse<String> r = postJson(port, contactJson("9876543210", "Asha"));

        assertThat(r.statusCode()).isEqualTo(503);
        JsonNode body = mapper.readTree(r.body());
        assertThat(body.get("code").asString()).isEqualTo("SERVICE_BUSY");
        assertThat(body.get("message").asString()).isEqualTo("The service is busy. Please try again.");
    }
}
