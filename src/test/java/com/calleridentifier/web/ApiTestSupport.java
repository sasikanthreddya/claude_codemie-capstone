package com.calleridentifier.web;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpResponse;

/** Small real-HTTP helper shared by the API integration tests. */
final class ApiTestSupport {

    static final HttpClient CLIENT = HttpClient.newHttpClient();

    private ApiTestSupport() {
    }

    static HttpResponse<String> post(int port, String contentType, String body) throws IOException, InterruptedException {
        return post(port, contentType, HttpRequest.BodyPublishers.ofString(body));
    }

    static HttpResponse<String> post(int port, String contentType, BodyPublisher body)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/contacts"))
                .POST(body);
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    static HttpResponse<String> postJson(int port, String json) throws IOException, InterruptedException {
        return post(port, "application/json", json);
    }

    static HttpResponse<String> get(int port, String path) throws IOException, InterruptedException {
        return CLIENT.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    static String contactJson(String number, String name) {
        return "{\"number\":\"" + number + "\",\"name\":\"" + name + "\"}";
    }
}
