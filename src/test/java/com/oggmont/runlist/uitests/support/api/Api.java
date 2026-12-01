package com.oggmont.runlist.uitests.support.api;

import com.oggmont.runlist.uitests.support.config.DevOnlyGuard;
import com.oggmont.runlist.uitests.support.config.TestConfig;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.NullNode;

/**
 * The API client for setup and cleanup (UI-Test-Design.md §5.3). It calls {@code API_URL} directly,
 * never through the UI's {@code /api} proxy, so nginx's rate limits don't apply. The words follow
 * the API: track and follow (the UI says song and favorite).
 *
 * <p>Plain {@code java.net.http} and Jackson: the UI suite only arranges state, so it needs no
 * REST framework. The API itself has its own suite (test-restapi-java).
 */
public final class Api {

    public static final JsonMapper JSON = JsonMapper.builder().build();

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    private Api() {
    }

    /** An answer: status, JSON body ({@link NullNode} when empty) and the {@code ETag} header. */
    public record Response(int status, JsonNode body, String etag) {
    }

    /** One request to {@code API_URL + path}. Any 2xx is success unless {@code expect} lists the statuses. */
    public static Response request(String method, String path, Request options) {
        String url = TestConfig.get().apiUrl() + path + options.queryString();
        DevOnlyGuard.requireDev("API_URL", url);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json");
        if (options.token != null) {
            builder.header("Authorization", "Bearer " + options.token);
        }
        options.headers.forEach(builder::header);
        if (options.body != null) {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(options.body)));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        HttpResponse<String> response;
        try {
            response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ApiException(method, path, 0, NullNode.getInstance(),
                    "the API doesn't answer at " + TestConfig.get().apiUrl() + " (" + e + "). Start the dev stack: make stack-up");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted: " + method + " " + path, e);
        }
        JsonNode body = parse(response.body());
        int status = response.statusCode();
        boolean ok = options.expect.length > 0
                ? Arrays.stream(options.expect).anyMatch(s -> s == status)
                : status >= 200 && status < 300;
        if (!ok) {
            throw new ApiException(method, path, status, body, null);
        }
        return new Response(status, body, response.headers().firstValue("ETag").orElse(null));
    }

    /** {@code GET} without a token (catalog and reference data). */
    public static JsonNode get(String path, Map<String, Object> query) {
        return request("GET", path, Request.with().query(query)).body();
    }

    private static JsonNode parse(String text) {
        if (text == null || text.isBlank()) {
            return NullNode.getInstance();
        }
        try {
            return JSON.readTree(text);
        } catch (RuntimeException e) {
            return JSON.getNodeFactory().stringNode(text);
        }
    }

    /** The options of one request, built fluently: {@code Request.with().token(t).body(map).expect(201)}. */
    public static final class Request {
        private String token;
        private Object body;
        private final Map<String, String> headers = new LinkedHashMap<>();
        private final Map<String, Object> query = new LinkedHashMap<>();
        private int[] expect = new int[0];

        public static Request with() {
            return new Request();
        }

        public Request token(String value) {
            this.token = value;
            return this;
        }

        public Request body(Object value) {
            this.body = value;
            return this;
        }

        public Request header(String name, String value) {
            headers.put(name, value);
            return this;
        }

        public Request query(Map<String, Object> values) {
            if (values != null) {
                query.putAll(values);
            }
            return this;
        }

        public Request expect(int... statuses) {
            this.expect = statuses;
            return this;
        }

        String queryString() {
            if (query.isEmpty()) {
                return "";
            }
            StringJoiner joiner = new StringJoiner("&", "?", "");
            query.forEach((k, v) -> {
                if (v != null) {
                    joiner.add(URLEncoder.encode(k, StandardCharsets.UTF_8) + "="
                            + URLEncoder.encode(String.valueOf(v), StandardCharsets.UTF_8));
                }
            });
            return joiner.toString();
        }
    }
}
