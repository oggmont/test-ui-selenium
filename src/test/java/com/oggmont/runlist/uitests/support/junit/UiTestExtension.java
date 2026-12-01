package com.oggmont.runlist.uitests.support.junit;

import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.browser.CacheDirs;
import com.oggmont.runlist.uitests.support.browser.CountsRequests;
import com.oggmont.runlist.uitests.support.browser.DriverFactory;
import com.oggmont.runlist.uitests.support.browser.Viewport;
import com.oggmont.runlist.uitests.support.config.TestConfig;
import com.oggmont.runlist.uitests.support.data.Fresh;
import com.oggmont.runlist.uitests.support.data.RunData;
import com.oggmont.runlist.uitests.support.tags.KnownIssue;
import com.oggmont.runlist.uitests.support.tags.Mock;
import com.oggmont.runlist.uitests.support.tags.Phone;
import com.oggmont.runlist.uitests.support.tags.ProdImage;
import com.oggmont.runlist.uitests.support.tags.Seed;
import com.oggmont.runlist.uitests.support.tags.Tablet;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import java.io.ByteArrayInputStream;
import java.lang.reflect.AnnotatedElement;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.LifecycleMethodExecutionExceptionHandler;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.junit.platform.commons.support.AnnotationSupport;
import org.openqa.selenium.logging.LogEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The suite's life cycle, for every class that extends {@link UiTest}:
 *
 * <ol>
 *   <li><b>Once per run</b> (root store, so also with parallel classes): the dev-only guard, a
 *       warm-up of the Vite dev server, and {@link RunData} (catalog, fixture users and
 *       playlists). The root store closes it after the last test, which deletes the fixture
 *       users. A failed setup is remembered: every class then fails at once with its cause.</li>
 *   <li><b>Before each test</b>: a new Chrome ({@code @Phone}/{@code @Tablet} viewport, BiDi for
 *       {@code @Mock}), the test's {@link Fresh} users, Allure labels and links.</li>
 *   <li><b>On a failure</b>: a screenshot, the URL, the page's HTML and the browser console are
 *       attached to the Allure report.</li>
 *   <li><b>After each test</b>, passed or failed: Chrome quits and the test's users are deleted.</li>
 * </ol>
 */
public final class UiTestExtension implements BeforeAllCallback, BeforeEachCallback, AfterEachCallback,
        TestExecutionExceptionHandler, LifecycleMethodExecutionExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(UiTestExtension.class);
    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(UiTestExtension.class);
    private static final Pattern CASE_ID = Pattern.compile("^(UT-[A-Z0-9]+-\\d{2})(?:-[HUIENFLPR]\\d+)?");
    /**
     * At most {@code parallelism} Chromes at once. JUnit's fork-join pool can add threads while
     * tests block, and every extra Chrome slows all the others down (page loads then time out).
     */
    private static final java.util.concurrent.Semaphore BROWSERS = new java.util.concurrent.Semaphore(Integer.getInteger(
            "junit.jupiter.execution.parallel.config.fixed.parallelism", 3), true);
    private static final String DESIGN = "https://github.com/oggmont/design-system-runlist/blob/main/UI-Test-Design.md";

    @Override
    public void beforeAll(ExtensionContext context) {
        runData(context);
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        RunData data = runData(context);
        TestConfig config = TestConfig.get();
        AnnotatedElement method = context.getRequiredTestMethod();
        Class<?> type = context.getRequiredTestClass();

        labels(context);
        if (annotated(method, type, ProdImage.class)) {
            requireProdImage(config);
        }
        if (annotated(method, type, Seed.class) && !config.hasAdmin()) {
            throw new IllegalStateException("This seed case needs the seed's admin: set APP_ADMIN_USERNAME and "
                    + "APP_ADMIN_PASSWORD (make env copies them from ../restapi-spring-runlist/.env).");
        }

        ExtensionContext.Store store = context.getStore(NAMESPACE);
        Fresh fresh = new Fresh(data);
        store.put(Fresh.class, fresh);
        BROWSERS.acquireUninterruptibly();
        store.put(BROWSERS, BROWSERS);
        java.nio.file.Path cacheDir = CacheDirs.take();
        Browser browser;
        try {
            browser = new Browser(DriverFactory.chrome(config, annotated(method, type, Mock.class),
                    annotated(method, type, CountsRequests.class), cacheDir), config, cacheDir);
        } catch (RuntimeException e) {
            CacheDirs.release(cacheDir);
            throw e;
        }
        store.put(Browser.class, browser);
        browser.setViewport(annotated(method, type, Phone.class) ? Viewport.PHONE
                : annotated(method, type, Tablet.class) ? Viewport.TABLET : Viewport.DESKTOP);

        Object instance = context.getRequiredTestInstance();
        if (instance instanceof UiTest test) {
            test.attach(browser, data, fresh, config);
        }
    }

    @Override
    public void handleTestExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        evidence(context);
        throw throwable;
    }

    @Override
    public void handleBeforeEachMethodExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        evidence(context);
        throw throwable;
    }

    @Override
    public void afterEach(ExtensionContext context) {
        ExtensionContext.Store store = context.getStore(NAMESPACE);
        Browser browser = store.remove(Browser.class, Browser.class);
        Fresh fresh = store.remove(Fresh.class, Fresh.class);
        try {
            if (browser != null) {
                browser.close();
            }
        } catch (RuntimeException e) {
            LOG.warn("Chrome didn't quit cleanly: {}", e.getMessage());
        } finally {
            if (store.remove(BROWSERS) != null) {
                BROWSERS.release();
            }
            if (fresh != null) {
                fresh.close();
            }
        }
    }

    // ---- run setup -------------------------------------------------------------------------------

    private static RunData runData(ExtensionContext context) {
        return context.getRoot().getStore(NAMESPACE).computeIfAbsent(Setup.class, k -> Setup.run(), Setup.class).get();
    }

    /** The outcome of the run's setup: the data, or why it failed. Closing it deletes the data. */
    private record Setup(RunData data, RuntimeException failure) implements AutoCloseable {

        static Setup run() {
            try {
                TestConfig config = TestConfig.get(); // the dev-only guard runs here
                LOG.info("Run {} · UI {} · API {} · Chrome {}", config.run(), config.uiUrl(), config.apiUrl(),
                        config.headless() ? "headless" : "headed");
                warmUp(config);
                return new Setup(RunData.create(), null);
            } catch (RuntimeException e) {
                return new Setup(null, e);
            }
        }

        RunData get() {
            if (failure != null) {
                throw new IllegalStateException("The run's setup failed: " + failure.getMessage(), failure);
            }
            return data;
        }

        @Override
        public void close() {
            if (data != null) {
                data.close();
            }
        }
    }

    /**
     * Asks the Vite dev server for the app and every screen's module once, so the first test
     * doesn't pay for the cold start (UT-X-05), and fails early when the UI isn't running.
     */
    static void warmUp(TestConfig config) {
        HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(10)).build();
        List<String> paths = List.of("/login", "/src/main.jsx", "/src/pages/LoginPage.jsx", "/src/pages/SignupPage.jsx",
                "/src/pages/HomePage.jsx", "/src/pages/SongsPage.jsx", "/src/pages/DiscoverPage.jsx",
                "/src/pages/PlaylistPage.jsx", "/src/pages/ProfilePage.jsx");
        for (String path : paths) {
            try {
                HttpResponse<Void> response = http.send(HttpRequest.newBuilder(URI.create(config.uiUrl() + path))
                        .timeout(Duration.ofSeconds(30)).build(), HttpResponse.BodyHandlers.discarding());
                if (path.equals("/login") && response.statusCode() != 200) {
                    throw new IllegalStateException("The UI answers " + response.statusCode() + " at " + config.uiUrl());
                }
            } catch (java.io.IOException e) {
                if (path.equals("/login")) {
                    throw new IllegalStateException("The UI doesn't answer at " + config.uiUrl() + " (" + e
                            + "). Start the dev stack: make stack-up");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private static void requireProdImage(TestConfig config) {
        try {
            HttpResponse<Void> response = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build().send(
                    HttpRequest.newBuilder(URI.create(config.prodImageUrl() + "/healthz")).timeout(Duration.ofSeconds(5)).build(),
                    HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() == 200) {
                return;
            }
        } catch (java.io.IOException e) {
            // reported below
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        throw new IllegalStateException("This prodimage case needs the UI's production image at " + config.prodImageUrl()
                + ". Start it: make stack-up-prod");
    }

    // ---- report ------------------------------------------------------------------------------------

    /** Allure: the flow as feature, a link to the design, and the finding of a known issue. */
    private static void labels(ExtensionContext context) {
        Class<?> type = context.getRequiredTestClass();
        Optional.ofNullable(type.getAnnotation(DisplayName.class)).ifPresent(d -> Allure.feature(d.value()));
        Matcher id = CASE_ID.matcher(context.getDisplayName());
        if (id.find()) {
            Allure.label("caseId", id.group());
            Allure.tms(id.group(), DESIGN + "#" + designAnchor(type));
        }
        AnnotationSupport.findAnnotation(context.getRequiredTestMethod(), KnownIssue.class)
                .ifPresent(issue -> Allure.issue(issue.value(),
                        "https://github.com/oggmont/test-ui-selenium/blob/main/docs/FINDINGS.md#" + issue.value().toLowerCase()));
    }

    private static String designAnchor(Class<?> type) {
        DisplayName name = type.getAnnotation(DisplayName.class);
        return name == null ? "11-test-cases-by-flow"
                : name.value().toLowerCase().replaceAll("[^a-z0-9 -]", "").replace(' ', '-');
    }

    /** What a failure needs to be understood without running it again. */
    private static void evidence(ExtensionContext context) {
        Browser browser = context.getStore(NAMESPACE).get(Browser.class, Browser.class);
        if (browser == null) {
            return;
        }
        try {
            Allure.attachment("Screenshot", "image/png", new ByteArrayInputStream(browser.screenshot()), AttachmentOptions.withFileExtension("png"));
        } catch (RuntimeException e) {
            LOG.debug("No screenshot: {}", e.getMessage());
        }
        try {
            Allure.attachment("URL", "text/plain", browser.currentUrl(), AttachmentOptions.withFileExtension("txt"));
            Allure.attachment("Page HTML", "text/html", browser.pageSource(), AttachmentOptions.withFileExtension("html"));
            List<LogEntry> console = browser.consoleEntries();
            if (!console.isEmpty()) {
                Allure.attachment("Browser console", "text/plain", browser.consoleText(console), AttachmentOptions.withFileExtension("txt"));
            }
        } catch (RuntimeException e) {
            LOG.debug("No page evidence: {}", e.getMessage());
        }
    }

    private static boolean annotated(AnnotatedElement method, Class<?> type, Class<? extends java.lang.annotation.Annotation> annotation) {
        return AnnotationSupport.isAnnotated(method, annotation) || AnnotationSupport.isAnnotated(type, annotation);
    }
}
