package com.calleridentifier.web;

import static com.calleridentifier.web.ApiTestSupport.contactJson;
import static com.calleridentifier.web.ApiTestSupport.get;
import static com.calleridentifier.web.ApiTestSupport.postJson;
import static com.calleridentifier.web.LookupTestSupport.LOOKUP_PATH;
import static com.calleridentifier.web.LookupTestSupport.lookupJson;
import static com.calleridentifier.web.LookupTestSupport.numberJson;
import static com.calleridentifier.web.LookupTestSupport.postLookup;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.calleridentifier.repository.ContactRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Real-HTTP tests of {@code POST /api/contacts/lookup} (CAL-2). Expected strings are literals on purpose. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class LookupApiIntegrationTest {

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

    private Set<String> propertyNames(JsonNode node) {
        return StreamSupport.stream(node.propertyNames().spliterator(), false).collect(Collectors.toSet());
    }

    private void save(String number, String name) throws Exception {
        assertThat(postJson(port, contactJson(number, name)).statusCode()).isEqualTo(201);
    }

    // ---- found / not found --------------------------------------------------------------------

    @Test
    void foundReturns200WithExactBody() throws Exception {
        save("9876543210", "Ravi Kumar");

        HttpResponse<String> r = lookupJson(port, numberJson("9876543210"));

        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.headers().firstValue("Content-Type").orElse("")).startsWith("application/json");
        JsonNode body = json(r);
        assertThat(propertyNames(body)).containsExactlyInAnyOrder("found", "name");
        assertThat(body.get("found").asBoolean()).isTrue();
        assertThat(body.get("name").asString()).isEqualTo("Ravi Kumar");
    }

    @Test
    void notFoundReturns200WithExactBodyAndNoNameProperty() throws Exception {
        save("9876543210", "Ravi Kumar");

        HttpResponse<String> r = lookupJson(port, numberJson("9876543299"));

        assertThat(r.statusCode()).isEqualTo(200);
        JsonNode body = json(r);
        assertThat(propertyNames(body)).containsExactlyInAnyOrder("found", "message");
        assertThat(body.get("found").asBoolean()).isFalse();
        assertThat(body.get("message").asString()).isEqualTo("No name found for this number");
        assertThat(r.body()).doesNotContain("Ravi Kumar");
    }

    @ParameterizedTest(name = "searched ''{0}''")
    @ValueSource(strings = {"9876543210", "98765 43210", "98765-43210", "+919876543210", "+91 98765-43210",
            "  9876543210  ", "+91 98765 43210"})
    void ac4VariantsFindTheSameStoredContact(String searched) throws Exception {
        save("9876543210", "Ravi Kumar");

        HttpResponse<String> r = lookupJson(port, numberJson(searched));

        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(json(r).get("name").asString()).isEqualTo("Ravi Kumar");
    }

    @Test
    void numberSavedInFormattedFormIsFoundByPlainNumber() throws Exception {
        save("+91 98765-43210", "Ravi Kumar");

        assertThat(json(lookupJson(port, numberJson("9876543210"))).get("name").asString()).isEqualTo("Ravi Kumar");
    }

    @Test
    void storedNameIsTheTrimmedNameFromSave() throws Exception {
        save("9876543210", "  Asha  ");

        assertThat(json(lookupJson(port, numberJson("9876543210"))).get("name").asString()).isEqualTo("Asha");
    }

    @Test
    void numberStartingWithZeroIsSearchable() throws Exception {
        save("0123456789", "Zero Start");

        assertThat(json(lookupJson(port, numberJson("0123456789"))).get("name").asString()).isEqualTo("Zero Start");
    }

    // ---- invalid ------------------------------------------------------------------------------

    @ParameterizedTest(name = "invalid number ''{0}''")
    @ValueSource(strings = {"", "   ", "98765abc10", "987654321", "98765432101", "+91", "919876543210",
            "+91 12345", "+91+919876543210"})
    void invalidNumberGives400ValidationErrorWithTheExactMessage(String number) throws Exception {
        save("9876543210", "Ravi Kumar");

        HttpResponse<String> r = lookupJson(port, numberJson(number));

        assertThat(r.statusCode()).isEqualTo(400);
        JsonNode body = json(r);
        assertThat(propertyNames(body)).containsExactlyInAnyOrder("code", "message");
        assertThat(body.get("code").asString()).isEqualTo("VALIDATION_ERROR");
        assertThat(body.get("message").asString()).isEqualTo("Please enter a valid phone number");
        assertThat(r.body()).doesNotContain("Ravi Kumar");
    }

    @ParameterizedTest(name = "body {0}")
    @ValueSource(strings = {
            "{}",
            "{\"number\":null}",
            "{\"number\":9876543210}",
            "{\"number\":true}",
            "{\"number\":[\"9876543210\"]}",
            "{\"number\":{\"a\":1}}",
            "{\"name\":\"Asha\"}",
            "null"
    })
    void missingNullOrNonStringNumberGives400ValidationError(String body) throws Exception {
        save("9876543210", "Ravi Kumar");

        HttpResponse<String> r = lookupJson(port, body);

        assertThat(r.statusCode()).isEqualTo(400);
        assertThat(json(r).get("code").asString()).isEqualTo("VALIDATION_ERROR");
        assertThat(json(r).get("message").asString()).isEqualTo("Please enter a valid phone number");
    }

    @Test
    void emptyBodyGives400NeverA500() throws Exception {
        HttpResponse<String> r = lookupJson(port, "");

        assertThat(r.statusCode()).isEqualTo(400);
        assertThat(json(r).get("code").asString()).isIn("BAD_REQUEST", "VALIDATION_ERROR");
    }

    @Test
    void unparseableJsonGives400BadRequest() throws Exception {
        HttpResponse<String> r = lookupJson(port, "{not json");

        assertThat(r.statusCode()).isEqualTo(400);
        JsonNode body = json(r);
        assertThat(body.get("code").asString()).isEqualTo("BAD_REQUEST");
        assertThat(body.get("message").asString()).isEqualTo("Request body must be valid JSON");
    }

    @Test
    void unknownExtraPropertyDoesNotCauseA500() throws Exception {
        // Pins ASM-3 with the actual behaviour: observed result is asserted below, not assumed.
        save("9876543210", "Ravi Kumar");

        HttpResponse<String> r = lookupJson(port, "{\"number\":\"9876543210\",\"extra\":1}");

        assertThat(r.statusCode()).isEqualTo(200); // observed: unknown properties are ignored (ASM-3)
    }

    // ---- content type, size, methods ----------------------------------------------------------

    @Test
    void wrongContentTypeGives415() throws Exception {
        HttpResponse<String> r = postLookup(port, "text/plain", numberJson("9876543210"));

        assertThat(r.statusCode()).isEqualTo(415);
        assertThat(json(r).get("code").asString()).isEqualTo("UNSUPPORTED_MEDIA_TYPE");
    }

    @Test
    void missingContentTypeGives415() throws Exception {
        assertThat(postLookup(port, null, numberJson("9876543210")).statusCode()).isEqualTo(415);
    }

    @Test
    void bodyOver16KbWithContentLengthGives413() throws Exception {
        HttpResponse<String> r = lookupJson(port, numberJson("9".repeat(17 * 1024)));

        assertThat(r.statusCode()).isEqualTo(413);
        assertThat(json(r).get("code").asString()).isEqualTo("PAYLOAD_TOO_LARGE");
    }

    @Test
    void chunkedBodyOver16KbGives413() throws Exception {
        byte[] big = numberJson("9".repeat(17 * 1024)).getBytes();

        HttpResponse<String> r = postLookup(port, "application/json",
                HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(big)));

        assertThat(r.statusCode()).isEqualTo(413);
        assertThat(json(r).get("code").asString()).isEqualTo("PAYLOAD_TOO_LARGE");
    }

    @Test
    void getOnTheLookupRouteNeverReturnsAName() throws Exception {
        // P-1 / ASM-7: a number can never be sent to the lookup through a URL.
        save("9876543210", "Ravi Kumar");

        HttpResponse<String> plain = get(port, LOOKUP_PATH);
        HttpResponse<String> withQuery = get(port, LOOKUP_PATH + "?number=9876543210");

        for (HttpResponse<String> r : List.of(plain, withQuery)) {
            assertThat(r.statusCode()).isIn(404, 405);
            assertThat(r.body()).doesNotContain("Ravi Kumar");
        }
    }

    @Test
    void corsPreflightIsNotAnswered() throws Exception {
        HttpRequest options = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + LOOKUP_PATH))
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .header("Origin", "http://evil.example")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type")
                .build();

        HttpResponse<String> r = ApiTestSupport.CLIENT.send(options, HttpResponse.BodyHandlers.ofString());

        assertThat(r.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
        assertThat(r.body()).doesNotContain("Ravi Kumar");
    }

    // ---- read-only, escaping, logging ---------------------------------------------------------

    @Test
    void lookupsNeverChangeStoredData() throws Exception {
        save("9876543210", "Ravi Kumar");

        lookupJson(port, numberJson("9876543210"));
        lookupJson(port, numberJson("9876543299"));
        lookupJson(port, numberJson("bad"));

        assertThat(rowCount()).isEqualTo(1);
        assertThat(repository.findNameByNumber("9876543210")).contains("Ravi Kumar");
        assertThat(repository.findNameByNumber("9876543299")).isEmpty();
    }

    @Test
    void htmlLookingNameIsReturnedVerbatimAsAJsonString() throws Exception {
        String name = "<img src=x onerror=alert(1)>";
        save("9876543210", name);

        HttpResponse<String> r = lookupJson(port, numberJson("9876543210"));

        assertThat(r.headers().firstValue("Content-Type").orElse("")).startsWith("application/json");
        assertThat(json(r).get("name").asString()).isEqualTo(name);
    }

    @Test
    void neitherTheNumberNorTheNameIsLogged(CapturedOutput output) throws Exception {
        save("9876543210", "LogCheckName Zq");

        lookupJson(port, numberJson("9876543210"));  // found
        lookupJson(port, numberJson("9876543299"));  // not found
        lookupJson(port, numberJson("98765abc10"));  // invalid

        assertThat(output.getAll()).doesNotContain("9876543210").doesNotContain("9876543299")
                .doesNotContain("98765abc10").doesNotContain("LogCheckName Zq");
    }
}
