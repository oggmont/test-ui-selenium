package com.oggmont.runlist.uitests.support.browser;

import com.oggmont.runlist.uitests.support.config.TestConfig;
import java.time.Duration;
import java.util.Map;
import java.util.logging.Level;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.UnexpectedAlertBehaviour;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.logging.LoggingPreferences;

/**
 * Starts Chrome, the suite's only browser (UI-Test-Design.md §3: Chrome stable is the reference).
 *
 * <p>Headless by default; {@code HEADLESS=false} opens real windows to watch a run. Selenium
 * Manager finds a chromedriver that matches the installed Chrome (or downloads one), so there is
 * nothing to install by hand. One new browser per test: every case starts with an empty
 * {@code sessionStorage}, and nothing (a request block, a cookie) leaks into the next case.
 */
public final class DriverFactory {

    private DriverFactory() {
    }

    /**
     * @param bidi true starts the session with WebDriver BiDi too ({@code webSocketUrl}), which the
     *             {@code mock} cases need to answer requests with canned responses
     * @param performanceLog true records DevTools network events, to count requests ({@link CountsRequests})
     * @param cacheDir       a disk cache directory from {@link CacheDirs} (HTTP cache only; the profile is new)
     */
    public static ChromeDriver chrome(TestConfig config, boolean bidi, boolean performanceLog, java.nio.file.Path cacheDir) {
        ChromeOptions options = new ChromeOptions();
        if (cacheDir != null) {
            options.addArguments("--disk-cache-dir=" + cacheDir);
        }
        if (config.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments(
                "--window-size=1400,1000",
                "--lang=en-US",
                "--no-first-run",
                "--no-default-browser-check",
                "--disable-search-engine-choice-screen",
                "--disable-features=Translate,PasswordLeakDetection,AutofillServerCommunication",
                "--disable-extensions");
        if (isLinux()) {
            // CI runners and containers: no setuid sandbox, and a small /dev/shm.
            options.addArguments("--no-sandbox", "--disable-dev-shm-usage");
        }
        // No "save password?" bubble or leak warning over the page after a form login.
        options.setExperimentalOption("prefs", Map.of(
                "credentials_enable_service", false,
                "profile.password_manager_enabled", false,
                "profile.password_manager_leak_detection", false));
        config.chromeBinary().ifPresent(options::setBinary);
        options.setPageLoadStrategy(PageLoadStrategy.NORMAL);
        // Alerts stay open, so a test can check that none appeared (markup must never run: I3).
        options.setUnhandledPromptBehaviour(UnexpectedAlertBehaviour.IGNORE);
        LoggingPreferences logs = new LoggingPreferences();
        logs.enable(LogType.BROWSER, Level.ALL);
        if (performanceLog) {
            // DevTools events as a log (Network.requestWillBeSent…), to count the app's requests.
            logs.enable(LogType.PERFORMANCE, Level.ALL);
        }
        options.setCapability("goog:loggingPrefs", logs);
        if (bidi) {
            options.setCapability("webSocketUrl", true);
        }
        ChromeDriver driver;
        try {
            driver = new ChromeDriver(options);
        } catch (org.openqa.selenium.SessionNotCreatedException e) {
            // A busy machine can miss Chrome's start-up deadline ("DevToolsActivePort file doesn't
            // exist"). That isn't the test's fault: try once more before failing it.
            driver = new ChromeDriver(options);
        }
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(60));
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(30));
        return driver;
    }

    private static boolean isLinux() {
        return System.getProperty("os.name", "").toLowerCase().contains("linux");
    }
}
