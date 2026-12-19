package com.calleridentifier.web;

import static com.calleridentifier.web.ApiTestSupport.contactJson;
import static com.calleridentifier.web.ApiTestSupport.get;
import static com.calleridentifier.web.ApiTestSupport.post;
import static com.calleridentifier.web.ApiTestSupport.postJson;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.calleridentifier.repository.ContactRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ContactApiIntegrationTest {

    @Value("${local.server.port}")
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    ContactRepository repository;

    @Autowired
    ObjectMapper mapper;

    @BeforeEach
    void clean() {
        jdbc.sql("DELETE FROM contacts").update();
    }

    private long rowCount() {
        return jdbc.sql("SELECT COUNT(*) FROM contacts").query(Long.class).single();
    }

    private JsonNode json(HttpResponse<String> response) {
        return mapper.readTree(response.body());
    }

    // ---- success --------------------------------------------------------------------------------

    @Test
    void validSaveReturns201AndStoresNormalisedRow() throws Exception {
        HttpResponse<String> r = postJson(port, contactJson("+91 98765-43210", "  Asha  "));

        assertThat(r.statusCode()).isEqualTo(201);
        assertThat(r.headers().firstValue("Content-Type").orElse("")).startsWith("application/json");
        JsonNode body = json(r);
        assertThat(body.get("message").asString()).isEqualTo("Contact saved");
        assertThat(body.get("contact").get("number").asString()).isEqualTo("9876543210");
        assertThat(body.get("contact").get("name").asString()).isEqualTo("Asha");
        assertThat(repository.findNameByNumber("9876543210")).contains("Asha");
        assertThat(rowCount()).isEqualTo(1);
    }

    @Test
    void numberStartingWithZeroIsAccepted() throws Exception {
        assertThat(postJson(port, contactJson("0123456789", "Asha")).statusCode()).isEqualTo(201);
        assertThat(repository.findNameByNumber("0123456789")).contains("Asha");
    }

    @Test
    void twoNumbersMayShareAName() throws Exception {
        assertThat(postJson(port, contactJson("9876543210", "Asha")).statusCode()).isEqualTo(201);
        assertThat(postJson(port, contactJson("9876543211", "Asha")).statusCode()).isEqualTo(201);
        assertThat(rowCount()).isEqualTo(2);
    }

    // ---- duplicates -----------------------------------------------------------------------------

    @Test
    void formattedThenPlainNumberIsDuplicate409() throws Exception {
        assertThat(postJson(port, contactJson("+91 98765-43210", "Asha")).statusCode()).isEqualTo(201);

        HttpResponse<String> r = postJson(port, contactJson("9876543210", "Asha"));

        assertThat(r.statusCode()).isEqualTo(409);
        JsonNode body = json(r);
        assertThat(body.get("code").asString()).isEqualTo("DUPLICATE_NUMBER");
        assertThat(body.get("message").asString()).isEqualTo("This number already exists");
        assertThat(body.has("errors")).isFalse();
        assertThat(rowCount()).isEqualTo(1);
    }

    @Test
    void sameNumberDifferentNameIs409AndStoredNameUnchanged() throws Exception {
        postJson(port, contactJson("9876543210", "Asha"));

        HttpResponse<String> r = postJson(port, contactJson("9876543210", "Someone Else"));

        assertThat(r.statusCode()).isEqualTo(409);
        assertThat(json(r).get("message").asString()).isEqualTo("This number already exists");
        assertThat(repository.findNameByNumber("9876543210")).contains("Asha");
        assertThat(rowCount()).isEqualTo(1);
    }

    // ---- validation -----------------------------------------------------------------------------

    @ParameterizedTest(name = "invalid number ''{0}''")
    @ValueSource(strings = {"98765abc10", "987654321", "98765432101", "", "919876543210"})
    void invalidNumberGives400WithNumberErrorOnlyAndNothingSaved(String number) throws Exception {
        HttpResponse<String> r = postJson(port, contactJson(number, "Asha"));

        assertThat(r.statusCode()).isEqualTo(400);
        JsonNode body = json(r);
        assertThat(body.get("code").asString()).isEqualTo("VALIDATION_ERROR");
        assertThat(body.get("message").asString()).isEqualTo("Please correct the highlighted field(s)");
        assertThat(body.get("errors").get("number").asString()).isEqualTo("Phone number: enter a valid 10-digit number");
        assertThat(body.get("errors").has("name")).isFalse();
        assertThat(rowCount()).isZero();
    }

    @ParameterizedTest(name = "invalid name ''{0}''")
    @ValueSource(strings = {"", "   ", "\\t"})
    void emptyOrWhitespaceNameGives400WithNameErrorOnly(String name) throws Exception {
        HttpResponse<String> r = postJson(port, contactJson("9876543210", name));

        assertThat(r.statusCode()).isEqualTo(400);
        JsonNode errors = json(r).get("errors");
        assertThat(errors.get("name").asString()).isEqualTo("Name: enter a name");
        assertThat(errors.has("number")).isFalse();
        assertThat(rowCount()).isZero();
    }

    @Test
    void bothInvalidReportsBothErrors() throws Exception {
        HttpResponse<String> r = postJson(port, contactJson("", "   "));

        assertThat(r.statusCode()).isEqualTo(400);
        JsonNode errors = json(r).get("errors");
        assertThat(errors.get("number").asString()).isEqualTo("Phone number: enter a valid 10-digit number");
        assertThat(errors.get("name").asString()).isEqualTo("Name: enter a name");
        assertThat(rowCount()).isZero();
    }

    // ---- JSON edge cases (R-6): never 500 -------------------------------------------------------

    @ParameterizedTest(name = "body {0}")
    @ValueSource(strings = {
            "{}",
            "{\"number\":\"9876543210\"}",
            "{\"name\":\"Asha\"}",
            "{\"number\":null,\"name\":null}",
            "{\"number\":9876543210,\"name\":\"Asha\"}",
            "{\"number\":\"9876543210\",\"name\":123}",
            "{\"number\":true,\"name\":false}",
            "{\"number\":[\"9876543210\"],\"name\":{\"a\":1}}",
            "null"
    })
    void missingNullOrNonStringValuesGive400ValidationErrorNeverCoerceNever500(String body) throws Exception {
        HttpResponse<String> r = postJson(port, body);

        assertThat(r.statusCode()).isEqualTo(400);
        assertThat(json(r).get("code").asString()).isEqualTo("VALIDATION_ERROR");
        assertThat(rowCount()).isZero();
    }

    @ParameterizedTest(name = "unparseable or non-object body {0}")
    @ValueSource(strings = {"{not json", "", "[]", "\"just a string\"", "42"})
    void malformedOrNonObjectBodyGives400Never500(String body) throws Exception {
        HttpResponse<String> r = postJson(port, body);

        assertThat(r.statusCode()).isEqualTo(400);
        assertThat(json(r).get("code").asString()).isIn("BAD_REQUEST", "VALIDATION_ERROR");
        assertThat(rowCount()).isZero();
    }

    @Test
    void malformedJsonGivesBadRequestBody() throws Exception {
        HttpResponse<String> r = postJson(port, "{not json");

        assertThat(r.statusCode()).isEqualTo(400);
        JsonNode body = json(r);
        assertThat(body.get("code").asString()).isEqualTo("BAD_REQUEST");
        assertThat(body.get("message").asString()).isEqualTo("Request body must be valid JSON");
    }

    // ---- content type, size, headers ------------------------------------------------------------

    @Test
    void wrongContentTypeGives415() throws Exception {
        HttpResponse<String> r = post(port, "text/plain", contactJson("9876543210", "Asha"));

        assertThat(r.statusCode()).isEqualTo(415);
        JsonNode body = json(r);
        assertThat(body.get("code").asString()).isEqualTo("UNSUPPORTED_MEDIA_TYPE");
        assertThat(body.get("message").asString()).isEqualTo("Content-Type must be application/json");
        assertThat(rowCount()).isZero();
    }

    @Test
    void missingContentTypeGives415() throws Exception {
        assertThat(post(port, null, contactJson("9876543210", "Asha")).statusCode()).isEqualTo(415);
        assertThat(rowCount()).isZero();
    }

    @Test
    void bodyOver16KbWithContentLengthGives413AndIsNotProcessed() throws Exception {
        String big = "x".repeat(17 * 1024);

        HttpResponse<String> r = postJson(port, contactJson("9876543210", big));

        assertThat(r.statusCode()).isEqualTo(413);
        JsonNode body = json(r);
        assertThat(body.get("code").asString()).isEqualTo("PAYLOAD_TOO_LARGE");
        assertThat(body.get("message").asString()).isEqualTo("Request is too large");
        assertThat(rowCount()).isZero();
    }

    @Test
    void chunkedBodyOver16KbGives413() throws Exception {
        byte[] big = contactJson("9876543210", "x".repeat(17 * 1024)).getBytes();

        HttpResponse<String> r = post(port, "application/json",
                HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(big)));

        assertThat(r.statusCode()).isEqualTo(413);
        assertThat(json(r).get("code").asString()).isEqualTo("PAYLOAD_TOO_LARGE");
        assertThat(rowCount()).isZero();
    }

    @Test
    void chunkedBodyUnderLimitIsProcessedNormally() throws Exception {
        byte[] ok = contactJson("9876543210", "Asha").getBytes();

        HttpResponse<String> r = post(port, "application/json",
                HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(ok)));

        assertThat(r.statusCode()).isEqualTo(201);
        assertThat(repository.findNameByNumber("9876543210")).contains("Asha");
    }

    @Test
    void bodyJustUnder16KbIsAccepted() throws Exception {
        String name = "n".repeat(15 * 1024);
        assertThat(postJson(port, contactJson("9876543210", name)).statusCode()).isEqualTo(201);
    }

    @Test
    void securityHeadersArePresentOnStaticAndApiResponses() throws Exception {
        List<HttpResponse<String>> responses = List.of(
                get(port, "/"),
                postJson(port, contactJson("9876543210", "Asha")),
                postJson(port, "{not json"));

        for (HttpResponse<String> r : responses) {
            assertThat(r.headers().firstValue("Content-Security-Policy")).contains(
                    "default-src 'self'; script-src 'self'; style-src 'self'; object-src 'none'; "
                            + "base-uri 'none'; frame-ancestors 'none'; form-action 'none'");
            assertThat(r.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
            assertThat(r.headers().firstValue("Referrer-Policy")).contains("no-referrer");
        }
        // CAL-2 hardening: the two API responses (save, malformed JSON) are no-store; the static page is not asserted.
        assertThat(responses.get(1).headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(responses.get(2).headers().firstValue("Cache-Control")).contains("no-store");
    }

    @Test
    void noGetLookupRouteExists() throws Exception {
        // P-14: there is still no GET lookup route (CAL-2 adds POST /api/contacts/lookup only). GET on the collection must not return contacts.
        HttpResponse<String> r = get(port, "/api/contacts");
        assertThat(r.statusCode()).isIn(404, 405);
        assertThat(get(port, "/api/contacts/9876543210").statusCode()).isEqualTo(404);
    }

    @Test
    void rootServesTheUi() throws Exception {
        HttpResponse<String> r = get(port, "/");
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).contains("data-testid=\"save-button\"");
    }
}
