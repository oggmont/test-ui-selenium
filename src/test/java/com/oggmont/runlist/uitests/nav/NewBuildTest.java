package com.oggmont.runlist.uitests.nav;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.NotFoundPage;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Mock;
import com.oggmont.runlist.uitests.support.tags.NotFound;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.ProdImage;
import java.time.Duration;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** After a deploy, a tab on the old build asks for chunks that no longer exist; the app reloads once. */
@Area.Nav
@DisplayName("UT-NAV-05 A new build under an open tab")
class NewBuildTest extends UiTest {

    private static final String SONGS_CHUNK = "/assets/SongsPage-[^/]*\\.js";

    private HomePage onProdHome() {
        browser.signInAs(fresh.user(), config.prodImageUrl(), "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.greeting()).startsWith("Good "));
        return home;
    }

    @Test @Happy @ProdImage @Mock @P3
    @DisplayName("UT-NAV-05-H1 Reload once and continue")
    void reloadOnceAndContinue() {
        browser.network().mock(SONGS_CHUNK, 404, "text/plain", "Not found", 1);
        HomePage home = onProdHome();
        home.header().clickNavLink("Songs");
        eventually(Duration.ofSeconds(30), () -> assertThat(home.heading()).isEqualTo("Songs"));
        assertThat(browser.path()).isEqualTo("/songs");
        assertThat(home.header().hasAccountMenu()).as("still signed in").isTrue();
    }

    @Test @NotFound @ProdImage @Mock @P3
    @DisplayName("UT-NAV-05-N1 No reload loop")
    void noReloadLoop() {
        browser.network().mock(SONGS_CHUNK, 404, "text/plain", "Not found", 0);
        HomePage home = onProdHome();
        home.header().clickNavLink("Songs");
        NotFoundPage page = new NotFoundPage(browser);
        eventually(Duration.ofSeconds(30), () -> assertThat(page.title()).isEqualTo("Something went wrong"));
        assertThat(page.text()).isEqualTo("Reload the page, or start from Home.");
        assertThat(page.hasGoHome()).isTrue();
        // A marker on this document: a reload would drop it. It must survive 10 s.
        browser.script("window.__noReload = true");
        Awaitility.await().pollDelay(Duration.ZERO).during(Duration.ofSeconds(10)).atMost(Duration.ofSeconds(12))
                .until(() -> Boolean.TRUE.equals(browser.script("return window.__noReload === true")));
    }
}
