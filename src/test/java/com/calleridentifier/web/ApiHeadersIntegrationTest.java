package com.calleridentifier.web;

import static com.calleridentifier.web.ApiTestSupport.contactJson;
import static com.calleridentifier.web.ApiTestSupport.get;
import static com.calleridentifier.web.ApiTestSupport.postJson;
import static com.calleridentifier.web.LookupTestSupport.LOOKUP_PATH;
import static com.calleridentifier.web.LookupTestSupport.lookupJson;
import static com.calleridentifier.web.LookupTestSupport.numberJson;
import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * DR-003 / DR-006: the hardening headers come from the one shared filter, so they must be on every
 * {@code /api/} response regardless of which component produced it (controller, exception handler, size filter,
 * or the framework's own 404/405). Edge paths are characterised and pinned with their actual behaviour.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiHeadersIntegrationTest {

    private static final String CSP = "default-src 'self'; script-src 'self'; style-src 'self'; object-src 'none'; "
            + "base-uri 'none'; frame-ancestors 'none'; form-action 'none'";

    private static final String STORED_NAME = "HeaderCheck Name";

    @Value("${local.server.port}")
    int port;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void clean() {
        jdbc.sql("DELETE FROM contacts").update();
    }

    private void assertAllHeaders(HttpResponse<String> r, boolean expectNoStore) {
        assertThat(r.headers().firstValue("Content-Security-Policy")).contains(CSP);
        assertThat(r.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(r.headers().firstValue("Referrer-Policy")).contains("no-referrer");
        if (expectNoStore) {
            assertThat(r.headers().firstValue("Cache-Control")).contains("no-store");
        }
    }

    private HttpResponse<String> send(String method, String rawPath, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + rawPath));
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body)).header("Content-Type", "application/json");
        }
        return ApiTestSupport.CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void everyLookupAndSaveOutcomeCarriesAllHeadersIncludingNoStore() throws Exception {
        Map<String, HttpResponse<String>> responses = new LinkedHashMap<>();
        responses.put("save 201", postJson(port, contactJson("9876543210", STORED_NAME)));
        responses.put("save 409", postJson(port, contactJson("9876543210", "Other")));
        responses.put("save 400", postJson(port, contactJson("bad", "x")));
        responses.put("lookup 200 found", lookupJson(port, numberJson("9876543210")));
        responses.put("lookup 200 not found", lookupJson(port, numberJson("9876543299")));
        responses.put("lookup 400 invalid", lookupJson(port, numberJson("bad")));
        responses.put("lookup 400 bad json", lookupJson(port, "{not json"));
        responses.put("lookup 413", lookupJson(port, numberJson("9".repeat(17 * 1024))));
        responses.put("lookup 415", LookupTestSupport.postLookup(port, "text/plain", numberJson("9876543210")));
        responses.put("GET lookup 405", get(port, LOOKUP_PATH));
        responses.put("GET unknown /api 404", get(port, "/api/does-not-exist"));

        int[] expectedStatus = {201, 409, 400, 200, 200, 400, 400, 413, 415};
        int i = 0;
        for (Map.Entry<String, HttpResponse<String>> e : responses.entrySet()) {
            if (i < expectedStatus.length) {
                assertThat(e.getValue().statusCode()).as(e.getKey()).isEqualTo(expectedStatus[i]);
            }
            assertAllHeaders(e.getValue(), true);
            i++;
        }
        assertThat(responses.get("GET lookup 405").statusCode()).isIn(404, 405);
        assertThat(responses.get("GET unknown /api 404").statusCode()).isEqualTo(404);
    }

    @Test
    void staticPageCarriesCspNosniffAndNoReferrer() throws Exception {
        // Cache-Control of the static page is deliberately not asserted (only /api/ is no-store).
        assertAllHeaders(get(port, "/"), false);
        assertAllHeaders(get(port, "/search.js"), false);
    }

    /**
     * DR-006: characterisation of the prefix rule (actual behaviour observed and pinned). Requests whose decoded,
     * path-parameter-free path starts with {@code /api/} are no-store; {@code /api} and {@code /API/...} are not
     * (they do not start with the lower-case prefix) but return 404 with no contact data. Alias spellings that
     * reach the controller ({@code /api/%63ontacts/lookup}, {@code /%61pi/...}, {@code ;x=1} path parameters)
     * are covered by {@link #aliasSpellingsThatReachTheControllerAreNoStore()}.
     * Each row: method, raw path, expected status, expected no-store.
     */
    @Test
    void edgePathsFollowThePrefixRuleAndNeverLeakContactData() throws Exception {
        postJson(port, contactJson("9876543210", STORED_NAME));
        String body = numberJson("9876543210");

        Object[][] expected = {
                {"GET", "/api", 404, false},
                {"POST", "/api", 404, false},
                {"GET", "/api/", 404, true},
                {"POST", "/api/", 404, true},
                {"GET", "/API/contacts/lookup", 404, false},
                {"POST", "/API/contacts/lookup", 404, false},
                {"GET", "/api//contacts/lookup", 404, true},
                {"POST", "/api//contacts/lookup", 404, true},
                {"GET", "/api/contacts/lookup/", 404, true},
                {"POST", "/api/contacts/lookup/", 404, true},
                {"GET", "/api/%63ontacts/lookup", 405, true},
                {"POST", "/api/%63ontacts/lookup", 200, true},
        };
        for (Object[] row : expected) {
            String method = (String) row[0];
            String path = (String) row[1];
            HttpResponse<String> r = send(method, path, "POST".equals(method) ? body : null);
            boolean noStore = r.headers().firstValue("Cache-Control").filter(v -> v.contains("no-store")).isPresent();
            String label = method + " " + path;

            assertThat(r.statusCode()).as(label + " status").isEqualTo(row[2]);
            assertThat(noStore).as(label + " no-store").isEqualTo(row[3]);
            assertThat(r.headers().firstValue("Content-Security-Policy")).as(label + " CSP").contains(CSP);
            // Invariants that matter whatever the pinned values: /api/ prefix => no-store; a name => no-store.
            if (path.startsWith("/api/")) {
                assertThat(noStore).as(label + " must be no-store").isTrue();
            }
            if (r.body().contains(STORED_NAME)) {
                assertThat(noStore).as(label + " returned a name, so it must be no-store").isTrue();
            }
            if (!path.startsWith("/api/")) {
                assertThat(r.body()).as(label + " must not return contact data").doesNotContain(STORED_NAME);
            }
        }
    }

    /**
     * CR2-002 / CR2-003: spellings whose raw URI does not start with {@code /api/} but which the container decodes
     * (percent-encoding) or strips of path parameters ({@code ;x=1}) to a routed API path. They return contact data,
     * so every one must carry no-store. Each row: method, raw path, request body, expected status.
     */
    @Test
    void aliasSpellingsThatReachTheControllerAreNoStore() throws Exception {
        postJson(port, contactJson("9876543210", STORED_NAME));
        String lookup = numberJson("9876543210");
        String save = contactJson("9876543211", "Alias Saved");

        Object[][] expected = {
                {"POST", "/api/contacts/lookup", lookup, 200},
                {"POST", "/api;x=1/contacts/lookup", lookup, 200},
                {"POST", "/%61pi/contacts/lookup", lookup, 200},
                {"POST", "/%61pi;x=1/contacts/lookup", lookup, 200},
                {"POST", "/api/contacts;x=1/lookup", lookup, 200},
                {"POST", "/api/contacts/lookup;x=1", lookup, 200},
                {"POST", "/api/contacts/lookup;", lookup, 200},
                {"POST", "/api;x=1/%63ontacts;y=2/lookup;z=3", lookup, 200},
                {"POST", "/api;x=1/contacts", save, 201},
                {"POST", "/%61pi/contacts", contactJson("9876543212", "Alias Saved 2"), 201},
        };
        for (Object[] row : expected) {
            String method = (String) row[0];
            String path = (String) row[1];
            HttpResponse<String> r = send(method, path, (String) row[2]);
            String label = method + " " + path;

            assertThat(r.statusCode()).as(label + " status").isEqualTo(row[3]);
            assertAllHeaders(r, true);
            boolean returnsData = r.body().contains(STORED_NAME) || r.body().contains("Alias Saved");
            assertThat(returnsData).as(label + " returns a stored name or saved contact").isTrue();
            assertThat(r.headers().firstValue("Cache-Control")).as(label + " no-store").contains("no-store");
        }

        // Rule stays case-sensitive and prefix-based: /API/... and /api are 404 without no-store and without data.
        for (String path : new String[] {"/API;x=1/contacts/lookup", "/%41PI/contacts/lookup", "/api;x=1"}) {
            HttpResponse<String> r = send("POST", path, lookup);
            assertThat(r.statusCode()).as(path + " status").isEqualTo(404);
            assertThat(r.body()).as(path + " must not return contact data").doesNotContain(STORED_NAME);
            assertThat(r.headers().firstValue("Cache-Control")).as(path + " no Cache-Control").isEmpty();
        }
    }

    /**
     * CR2-003: spellings that must not reach the controller with data (encoded slash, doubled slash, dot segments).
     * Whatever status the container gives, no contact data may be returned. Only the data guarantee is asserted.
     */
    @Test
    void malformedSpellingsNeverReturnContactData() throws Exception {
        postJson(port, contactJson("9876543210", STORED_NAME));
        String body = numberJson("9876543210");

        String[] paths = {
                "/api%2Fcontacts/lookup",
                "/api%2fcontacts%2flookup",
                "/api/contacts%2Flookup",
                "//api/contacts/lookup",
                "/api/./contacts/lookup",
                "/x/../api/contacts/lookup",
        };
        for (String path : paths) {
            HttpResponse<String> r = send("POST", path, body);
            assertThat(r.statusCode()).as(path + " status").isGreaterThanOrEqualTo(400);
            assertThat(r.body()).as(path + " must not return contact data").doesNotContain(STORED_NAME);
        }
    }
}
