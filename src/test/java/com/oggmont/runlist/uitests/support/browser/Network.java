package com.oggmont.runlist.uitests.support.browser;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.openqa.selenium.bidi.network.AddInterceptParameters;
import org.openqa.selenium.bidi.network.BytesValue;
import org.openqa.selenium.bidi.network.ContinueRequestParameters;
import org.openqa.selenium.bidi.network.Header;
import org.openqa.selenium.bidi.network.InterceptPhase;
import org.openqa.selenium.bidi.network.ProvideResponseParameters;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;
import tools.jackson.databind.JsonNode;

/**
 * Network failures and canned answers (UI-Test-Design.md §8 R1/R2, tags {@code intercept} and
 * {@code mock}).
 *
 * <ul>
 *   <li>{@link #block}: a real network failure (status 0 in the app) through the Chrome DevTools
 *       Protocol command {@code Network.setBlockedURLs}. It is sent with
 *       {@link ChromeDriver#executeCdpCommand}, which doesn't depend on the Chrome version (no
 *       {@code selenium-devtools-vNNN} jar). The block matches every method and survives
 *       reloads until {@link #unblock()}: block a write's URL only after the page has loaded.</li>
 *   <li>{@link #mock}: answers matching requests with a status and a JSON body of our choosing,
 *       through WebDriver BiDi ({@code network.addIntercept} + {@code network.provideResponse}),
 *       the W3C protocol that replaces CDP. The test's session must start with BiDi on (the
 *       {@code @Mock} tag does that).</li>
 * </ul>
 */
public final class Network implements AutoCloseable {

    private final ChromeDriver driver;
    private org.openqa.selenium.bidi.module.Network bidi;
    private final List<String> intercepts = new ArrayList<>();
    private final List<Mock> mocks = new ArrayList<>();

    Network(ChromeDriver driver) {
        this.driver = driver;
    }

    /** Blocks requests whose URL matches any of the patterns ({@code *} wildcards, as Chrome takes them). */
    public void block(String... patterns) {
        driver.executeCdpCommand("Network.enable", Map.of());
        driver.executeCdpCommand("Network.setBlockedURLs", Map.of("urls", List.of(patterns)));
    }

    /** Lifts every block. */
    public void unblock() {
        driver.executeCdpCommand("Network.setBlockedURLs", Map.of("urls", List.of()));
    }

    /**
     * Answers requests whose path matches {@code pathRegex} completely (any host, port and query)
     * with {@code status} and {@code body}, the next {@code times} times (0: always). Other
     * requests go out unchanged.
     */
    public synchronized void mock(String pathRegex, int status, String contentType, String body, int times) {
        org.openqa.selenium.bidi.module.Network network = bidi();
        // A literal path is intercepted alone; a pattern (a hashed chunk name) intercepts every request.
        AddInterceptParameters intercept = new AddInterceptParameters(InterceptPhase.BEFORE_REQUEST_SENT);
        if (pathRegex.matches("[A-Za-z0-9/_.-]+")) {
            intercept.urlPattern(new org.openqa.selenium.bidi.network.UrlPattern().pathname(pathRegex));
        }
        intercepts.add(network.addIntercept(intercept));
        mocks.add(new Mock(java.util.regex.Pattern.compile(pathRegex), status, contentType, body, times));
    }

    /** Answers GETs and other requests to {@code pathRegex} with JSON, always. */
    public void mockJson(String pathRegex, int status, String json) {
        mock(pathRegex, status, "application/json", json, 0);
    }

    private org.openqa.selenium.bidi.module.Network bidi() {
        if (bidi == null) {
            if (driver.getCapabilities().getCapability("webSocketUrl") == null) {
                throw new IllegalStateException("Mocking needs WebDriver BiDi: tag the test @Mock so its browser starts with it.");
            }
            bidi = new org.openqa.selenium.bidi.module.Network(driver);
            bidi.onBeforeRequestSent(event -> {
                if (!event.isBlocked()) {
                    return;
                }
                String requestId = event.getRequest().getRequestId();
                Mock mock = find(event.getRequest().getUrl());
                // Answer off the event thread: a BiDi command sent from inside its own event
                // callback waits for a reply that thread would have to read (a deadlock).
                ANSWERS.execute(() -> answer(requestId, mock));
            });
        }
        return bidi;
    }

    private static final java.util.concurrent.ExecutorService ANSWERS = java.util.concurrent.Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "bidi-mock");
        t.setDaemon(true);
        return t;
    });

    private void answer(String requestId, Mock mock) {
        try {
            if (mock == null) {
                bidi.continueRequest(new ContinueRequestParameters(requestId));
                return;
            }
            bidi.provideResponse(new ProvideResponseParameters(requestId)
                        .statusCode(mock.status)
                        .reasonPhrase(mock.status < 400 ? "OK" : "Not Found")
                        .headers(List.of(
                                new Header("Content-Type", new BytesValue(BytesValue.Type.STRING, mock.contentType)),
                                new Header("Cache-Control", new BytesValue(BytesValue.Type.STRING, "no-store"))))
                        .body(new BytesValue(BytesValue.Type.BASE64,
                    java.util.Base64.getEncoder().encodeToString(mock.body.getBytes(StandardCharsets.UTF_8)))));
        } catch (RuntimeException e) {
            // The page navigated away or the browser closed: the request is gone anyway.
        }
    }

    private synchronized Mock find(String url) {
        String path = java.net.URI.create(url).getPath();
        for (Mock mock : mocks) {
            if (mock.path.matcher(path).matches() && (mock.times == 0 || mock.used.getAndIncrement() < mock.times)) {
                return mock;
            }
        }
        return null;
    }

    /**
     * The requests the page sent since the last call, as {@code "METHOD url"}, read from Chrome's
     * performance log ({@code Network.requestWillBeSent} events). Version-independent, no proxy.
     */
    public List<String> sentRequests() {
        List<String> sent = new ArrayList<>();
        for (LogEntry entry : driver.manage().logs().get(LogType.PERFORMANCE)) {
            String text = entry.getMessage();
            if (!text.contains("\"Network.requestWillBeSent\"")) {
                continue;
            }
            JsonNode request = com.oggmont.runlist.uitests.support.api.Api.JSON.readTree(text)
                    .path("message").path("params").path("request");
            sent.add(request.path("method").asString() + " " + request.path("url").asString());
        }
        return sent;
    }

    /** Grants clipboard access to {@code origin} (Copy link, UT-PL-04). False when Chrome refuses. */
    public boolean grantClipboard(String origin) {
        try {
            driver.executeCdpCommand("Browser.grantPermissions", Map.of(
                    "origin", origin,
                    "permissions", List.of("clipboardReadWrite", "clipboardSanitizedWrite")));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public void close() {
        if (bidi != null) {
            for (String id : intercepts) {
                try {
                    bidi.removeIntercept(id);
                } catch (RuntimeException ignored) {
                    // the browser is closing anyway
                }
            }
            bidi.close();
        }
    }

    private record Mock(java.util.regex.Pattern path, int status, String contentType, String body, int times, AtomicInteger used) {
        Mock(java.util.regex.Pattern path, int status, String contentType, String body, int times) {
            this(path, status, contentType, body, times, new AtomicInteger());
        }
    }
}
