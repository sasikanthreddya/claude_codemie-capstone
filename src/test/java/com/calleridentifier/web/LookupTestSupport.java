package com.calleridentifier.web;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpResponse;

/** Real-HTTP helper for the lookup route; reuses {@link ApiTestSupport#CLIENT} (ApiTestSupport itself is unchanged). */
final class LookupTestSupport {

    static final String LOOKUP_PATH = "/api/contacts/lookup";

    private LookupTestSupport() {
    }

    static HttpResponse<String> postLookup(int port, String contentType, String body)
            throws IOException, InterruptedException {
        return postLookup(port, contentType, HttpRequest.BodyPublishers.ofString(body));
    }

    static HttpResponse<String> postLookup(int port, String contentType, BodyPublisher body)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + LOOKUP_PATH))
                .POST(body);
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        return ApiTestSupport.CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    static HttpResponse<String> lookupJson(int port, String json) throws IOException, InterruptedException {
        return postLookup(port, "application/json", json);
    }

    /** Builds {@code {"number":"..."}} with the value JSON-escaped for quotes and backslashes only. */
    static String numberJson(String number) {
        return "{\"number\":\"" + number.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}";
    }
}
