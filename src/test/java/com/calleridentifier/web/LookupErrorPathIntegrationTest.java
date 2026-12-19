package com.calleridentifier.web;

import static com.calleridentifier.web.LookupTestSupport.lookupJson;
import static com.calleridentifier.web.LookupTestSupport.numberJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.calleridentifier.repository.ContactRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * DR-003: error paths of the lookup. A database failure must be 503/500 with a fixed body, never
 * "No name found", and neither the searched number, a name nor the exception message may reach the
 * response or the log. GlobalExceptionHandlerTest is not edited; this is a separate class.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class LookupErrorPathIntegrationTest {

    private static final String CSP = "default-src 'self'; script-src 'self'; style-src 'self'; object-src 'none'; "
            + "base-uri 'none'; frame-ancestors 'none'; form-action 'none'";

    @Value("${local.server.port}")
    int port;

    @MockitoBean
    ContactRepository repository;

    private final ObjectMapper mapper = JsonMapper.builder().build();

    private void assertHardeningHeaders(HttpResponse<String> r) {
        assertThat(r.headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(r.headers().firstValue("Content-Security-Policy")).contains(CSP);
    }

    @Test
    void databaseUnavailableGives503ServiceBusyNeverNotFound(CapturedOutput output) throws Exception {
        when(repository.findNameByNumber(anyString()))
                .thenThrow(new DataAccessResourceFailureException("db down for 9876543210 SecretDbText"));

        HttpResponse<String> r = lookupJson(port, numberJson("9876543210"));

        assertThat(r.statusCode()).isEqualTo(503);
        JsonNode body = mapper.readTree(r.body());
        assertThat(body.get("code").asString()).isEqualTo("SERVICE_BUSY");
        assertThat(body.get("message").asString()).isEqualTo("The service is busy. Please try again.");
        assertThat(r.body()).doesNotContain("9876543210").doesNotContain("SecretDbText")
                .doesNotContain("at com.").doesNotContain("No name found").doesNotContain("\"found\"");
        assertHardeningHeaders(r);
        assertThat(output.getAll()).doesNotContain("9876543210").doesNotContain("SecretDbText");
    }

    @Test
    void lockTimeoutGives503NeverNotFound(CapturedOutput output) throws Exception {
        when(repository.findNameByNumber(anyString()))
                .thenThrow(new CannotAcquireLockException("lock timeout on 9876543211 SecretLockText"));

        HttpResponse<String> r = lookupJson(port, numberJson("9876543211"));

        assertThat(r.statusCode()).isEqualTo(503);
        JsonNode body = mapper.readTree(r.body());
        assertThat(body.get("code").asString()).isEqualTo("SERVICE_BUSY");
        assertThat(body.get("message").asString()).isEqualTo("The service is busy. Please try again.");
        assertThat(r.body()).doesNotContain("9876543211").doesNotContain("SecretLockText")
                .doesNotContain("No name found").doesNotContain("\"found\"");
        assertHardeningHeaders(r);
        assertThat(output.getAll()).doesNotContain("9876543211").doesNotContain("SecretLockText");
    }

    @Test
    void unexpectedRuntimeExceptionGives500InternalErrorAndLeaksNothing(CapturedOutput output) throws Exception {
        when(repository.findNameByNumber(anyString()))
                .thenThrow(new RuntimeException("boom number 9876543212 name SecretPersonName"));

        HttpResponse<String> r = lookupJson(port, numberJson("9876543212"));

        assertThat(r.statusCode()).isEqualTo(500);
        JsonNode body = mapper.readTree(r.body());
        assertThat(body.get("code").asString()).isEqualTo("INTERNAL_ERROR");
        assertThat(body.get("message").asString()).isEqualTo("Unexpected error. Please try again.");
        assertThat(r.body()).doesNotContain("9876543212").doesNotContain("SecretPersonName").doesNotContain("boom")
                .doesNotContain("at com.").doesNotContain("No name found").doesNotContain("\"found\"");
        assertHardeningHeaders(r);

        assertThat(output.getAll()).contains("Unexpected error");
        assertThat(output.getAll()).doesNotContain("9876543212").doesNotContain("SecretPersonName")
                .doesNotContain("boom");
    }

    @Test
    void invalidInputNeverReachesTheRepository() throws Exception {
        lookupJson(port, numberJson("98765abc10"));
        lookupJson(port, numberJson(""));
        lookupJson(port, "{}");
        lookupJson(port, numberJson("919876543210"));

        verify(repository, never()).findNameByNumber(anyString());
    }
}
