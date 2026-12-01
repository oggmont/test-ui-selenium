package com.oggmont.runlist.uitests.support.browser;

import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.config.TestConfig;
import io.qameta.allure.Step;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.openqa.selenium.NoAlertPresentException;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WindowType;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * One test's Chrome: navigation by app path, the URL, browser storage, fast login (§5.4), the
 * viewport, the network helpers and what a failure report needs (screenshot, page, console).
 *
 * <p>Page objects and tests use this instead of the raw {@link WebDriver}, so every navigation
 * goes to {@code UI_URL} (dev) and waits are the suite's own.
 */
public final class Browser implements AutoCloseable {

    /** Where the app keeps the refresh token (UI-Design.md D-11): sessionStorage, never localStorage. */
    public static final String REFRESH_KEY = "runlist.refresh_token";

    private final ChromeDriver driver;
    private final TestConfig config;
    private final Network network;
    private Viewport viewport = Viewport.DESKTOP;

    private final java.nio.file.Path cacheDir;

    public Browser(ChromeDriver driver, TestConfig config, java.nio.file.Path cacheDir) {
        this.driver = driver;
        this.config = config;
        this.network = new Network(driver);
        this.cacheDir = cacheDir;
    }

    public WebDriver driver() {
        return driver;
    }

    public TestConfig config() {
        return config;
    }

    public Network network() {
        return network;
    }

    public Duration timeout() {
        return config.timeout();
    }

    /** A wait with the suite's timeout (or {@code seconds}), polling every 100 ms. */
    public WebDriverWait waiting(Duration timeout) {
        WebDriverWait wait = new WebDriverWait(driver, timeout, Duration.ofMillis(100));
        wait.ignoring(org.openqa.selenium.StaleElementReferenceException.class);
        return wait;
    }

    public <T> T waitUntil(Function<WebDriver, T> condition) {
        return waiting(timeout()).until(condition);
    }

    // ---- navigation ------------------------------------------------------------------------------

    /** Opens a path of the app, e.g. {@code /songs?q=come+together}. */
    @Step("Open {path}")
    public void open(String path) {
        driver.get(config.uiUrl() + path);
    }

    /** Opens a full URL (only dev URLs: the UI, or the production image for {@code prodimage}). */
    @Step("Open {url}")
    public void openUrl(String url) {
        com.oggmont.runlist.uitests.support.config.DevOnlyGuard.requireDev("url", url);
        driver.get(url);
    }

    /** The path and query, e.g. {@code /songs?q=come+together}. */
    public String path() {
        Object value = driver.executeScript("return location.pathname + location.search");
        return value == null ? "" : value.toString();
    }

    /** Waits until the path and query are exactly {@code expected}. */
    public void waitForPath(String expected) {
        waitForPath(Pattern.compile(Pattern.quote(expected)), expected);
    }

    /** Waits until the path and query match {@code pattern} completely. */
    public void waitForPath(Pattern pattern) {
        waitForPath(pattern, pattern.pattern());
    }

    private void waitForPath(Pattern pattern, String description) {
        try {
            waiting(timeout()).until(d -> pattern.matcher(path()).matches());
        } catch (TimeoutException e) {
            throw new AssertionError("Expected the URL path " + description + ", but it is " + path(), e);
        }
    }

    public void reload() {
        driver.navigate().refresh();
    }

    public void back() {
        driver.navigate().back();
    }

    public void forward() {
        driver.navigate().forward();
    }

    // ---- session -----------------------------------------------------------------------------------

    /**
     * Fast login (§5.4): a new refresh token from the API for {@code user} goes into this origin's
     * sessionStorage before the app's own scripts run (a CDP script for new documents, removed
     * right after), and {@code path} opens: one page load. The app exchanges the token for a
     * session on start. Only the Login and Sign up cases use the forms.
     */
    @Step("Sign in as {user} (fast login) and open {path}")
    public void signInAs(TestUser user, String path) {
        signInAs(user, config.uiUrl(), path);
    }

    /** Fast login on another dev origin of the app (the production image, {@code prodimage} cases). */
    @Step("Sign in as {user} (fast login) on {origin}{path}")
    public void signInAs(TestUser user, String origin, String path) {
        com.oggmont.runlist.uitests.support.config.DevOnlyGuard.requireDev("origin", origin);
        String token = user.newRefreshToken();
        String source = "if (location.origin === %s) sessionStorage.setItem(%s, %s);".formatted(
                json(java.net.URI.create(origin).resolve("/").toString().replaceAll("/$", "")), json(REFRESH_KEY), json(token));
        Map<String, Object> added = driver.executeCdpCommand("Page.addScriptToEvaluateOnNewDocument", Map.of("source", source));
        try {
            openUrl(origin + path);
        } finally {
            driver.executeCdpCommand("Page.removeScriptToEvaluateOnNewDocument", Map.of("identifier", added.get("identifier")));
        }
    }

    private static String json(String value) {
        return com.oggmont.runlist.uitests.support.api.Api.JSON.writeValueAsString(value);
    }

    public String currentUrl() {
        String url = driver.getCurrentUrl();
        return url == null ? "" : url;
    }

    public String sessionItem(String key) {
        return (String) driver.executeScript("return sessionStorage.getItem(arguments[0])", key);
    }

    public void setSessionItem(String key, String value) {
        driver.executeScript("sessionStorage.setItem(arguments[0], arguments[1])", key, value);
    }

    @SuppressWarnings("unchecked")
    public List<String> sessionKeys() {
        return (List<String>) driver.executeScript("return Object.keys(sessionStorage)");
    }

    @SuppressWarnings("unchecked")
    public List<String> localKeys() {
        return (List<String>) driver.executeScript("return Object.keys(localStorage)");
    }

    // ---- windows and viewport ----------------------------------------------------------------------

    /**
     * Sets the layout's exact viewport through Chrome's device metrics emulation, the same in
     * headless and headed runs (a window size would include the browser's own toolbars).
     */
    public void setViewport(Viewport size) {
        this.viewport = size;
        driver.executeCdpCommand("Emulation.setDeviceMetricsOverride", Map.of(
                "width", size.width(),
                "height", size.height(),
                "deviceScaleFactor", 1,
                "mobile", false));
    }

    public Viewport viewport() {
        return viewport;
    }

    /**
     * Opens {@code url} in a new tab (a new browsing context: its own, empty sessionStorage), waits
     * until its path settles, returns it, and closes the tab.
     */
    public String pathInNewTab(String path, Function<String, Boolean> settled) {
        String first = driver.getWindowHandle();
        driver.switchTo().newWindow(WindowType.TAB);
        try {
            setViewport(viewport);
            open(path);
            waiting(timeout()).until(d -> settled.apply(path()));
            return path();
        } finally {
            driver.close();
            driver.switchTo().window(first);
        }
    }

    // ---- scripts, alerts, report material ----------------------------------------------------------

    public Object script(String script, Object... args) {
        return driver.executeScript(script, args);
    }

    public Object asyncScript(String script, Object... args) {
        return driver.executeAsyncScript(script, args);
    }

    /** True when a JavaScript alert, confirm or prompt is open (markup that ran: case I3). */
    public boolean alertOpen() {
        try {
            driver.switchTo().alert();
            return true;
        } catch (NoAlertPresentException e) {
            return false;
        }
    }

    public byte[] screenshot() {
        return driver.getScreenshotAs(OutputType.BYTES);
    }

    public String pageSource() {
        return driver.getPageSource();
    }

    /** The browser console since the last call (Chrome's {@code goog:loggingPrefs}). */
    public List<LogEntry> consoleEntries() {
        return driver.manage().logs().get(LogType.BROWSER).getAll();
    }

    public String consoleText(List<LogEntry> entries) {
        return entries.stream().map(e -> e.getLevel() + " " + e.getMessage()).collect(Collectors.joining("\n"));
    }

    /** A pause after a page action, only when {@code SLOW_MO} is set (to watch a headed run). */
    public void slowMo() {
        long millis = config.slowMo().toMillis();
        if (millis > 0) {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void close() {
        try {
            network.close();
        } finally {
            try {
                driver.quit();
            } finally {
                CacheDirs.release(cacheDir);
            }
        }
    }
}
