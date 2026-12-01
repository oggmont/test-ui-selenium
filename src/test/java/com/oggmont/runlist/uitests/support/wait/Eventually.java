package com.oggmont.runlist.uitests.support.wait;

import com.oggmont.runlist.uitests.support.config.TestConfig;
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.function.Predicate;
import org.awaitility.Awaitility;
import org.awaitility.core.ThrowingRunnable;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;

/**
 * Waits for a condition, never a fixed sleep (UI-Test-Design.md §4.7): an assertion is retried
 * every 100 ms until it holds or the timeout ends, and then its own message is reported.
 *
 * <pre>{@code eventually(() -> assertThat(home.favoritesCount()).isEqualTo("2 of 5 · public, A–Z"));}</pre>
 *
 * <p>Page objects read the page as it is right now, so an element that isn't rendered yet (or was
 * re-rendered) is just another failed attempt here.
 */
public final class Eventually {

    /** How long the UI's error states take: the app retries a failed read twice first. */
    public static final Duration FAILURE_STATE = Duration.ofSeconds(25);

    private Eventually() {
    }

    public static void eventually(ThrowingRunnable assertion) {
        eventually(TestConfig.get().timeout(), assertion);
    }

    public static void eventually(Duration timeout, ThrowingRunnable assertion) {
        Awaitility.await()
                .atMost(timeout)
                .pollDelay(Duration.ZERO)
                .pollInterval(Duration.ofMillis(100))
                .ignoreExceptionsMatching(Eventually::retryable)
                .untilAsserted(assertion);
    }

    /**
     * "Nothing happens": the assertion must hold the whole time {@code duration} lasts (e.g. no
     * search starts within the 300 ms pause, no second toast appears). Not a sleep: it checks all along.
     */
    public static void stays(Duration duration, ThrowingRunnable assertion) {
        Awaitility.await()
                .pollDelay(Duration.ZERO)
                .pollInterval(Duration.ofMillis(100))
                .during(duration)
                .atMost(duration.plusSeconds(5))
                .ignoreExceptionsMatching(Eventually::retryable)
                .untilAsserted(assertion);
    }

    /** Polls {@code supplier} until {@code done} holds (an API state); returns the last value. */
    public static <T> T eventually(Callable<T> supplier, Predicate<T> done, Duration timeout) {
        return Awaitility.await()
                .atMost(timeout)
                .pollDelay(Duration.ZERO)
                .pollInterval(Duration.ofMillis(250))
                .ignoreExceptionsMatching(Eventually::retryable)
                .until(supplier, done::test);
    }

    private static boolean retryable(Throwable e) {
        return e instanceof NoSuchElementException || e instanceof StaleElementReferenceException;
    }
}
