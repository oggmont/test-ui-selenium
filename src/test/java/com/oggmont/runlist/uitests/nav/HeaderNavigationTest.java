package com.oggmont.runlist.uitests.nav;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.DiscoverPage;
import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Keys;

@Area.Nav
@DisplayName("UT-NAV-01 Header navigation")
class HeaderNavigationTest extends UiTest {

    @Test @Happy @P1
    @DisplayName("UT-NAV-01-H1 Nav links")
    void navLinks() {
        browser.signInAs(fresh.user(), "/");
        Header header = new Header(browser);
        for (List<String> step : List.of(List.of("Songs", "/songs"), List.of("Discover", "/discover"), List.of("Home", "/"))) {
            String name = step.get(0);
            header.clickNavLink(name);
            browser.waitForPath(step.get(1));
            eventually(() -> assertThat(header.navLinkCurrent(name)).isEqualTo("page"));
            for (String other : List.of("Home", "Songs", "Discover")) {
                if (!other.equals(name)) {
                    assertThat(header.navLinkCurrent(other)).as(other + " isn't current").isNull();
                }
            }
        }
    }

    @Test @Happy @P2
    @DisplayName("UT-NAV-01-H2 Logo goes Home")
    void logoGoesHome() {
        browser.signInAs(fresh.user(), "/discover");
        new DiscoverPage(browser).waitForHeading();
        new Header(browser).clickLogo();
        browser.waitForPath("/");
    }

    @Test @Happy @P2
    @DisplayName("UT-NAV-01-H3 My profile")
    void myProfile() {
        TestUser me = fresh.user();
        browser.signInAs(me, "/");
        new Header(browser).goToMyProfile();
        browser.waitForPath("/u/" + me.username());
    }

    @Test @Happy @P2
    @DisplayName("UT-NAV-01-H4 /me redirects")
    void meRedirects() {
        TestUser me = fresh.user();
        browser.signInAs(me, "/me");
        browser.waitForPath("/u/" + me.username());
    }

    @Test @Happy @P2
    @DisplayName("UT-NAV-01-H5 Back and Forward")
    void backAndForward() {
        browser.signInAs(fresh.user(), "/");
        HomePage home = new HomePage(browser);
        home.waitForHeading();
        home.header().clickNavLink("Songs");
        eventually(() -> assertThat(home.heading()).isEqualTo("Songs"));
        home.header().clickNavLink("Discover");
        eventually(() -> assertThat(home.heading()).isEqualTo("Discover playlists"));
        browser.back();
        browser.waitForPath("/songs");
        eventually(() -> assertThat(new SongsPage(browser).heading()).isEqualTo("Songs"));
        browser.back();
        browser.waitForPath("/");
        eventually(() -> assertThat(home.greeting()).startsWith("Good "));
        browser.forward();
        browser.waitForPath("/songs");
        eventually(() -> assertThat(home.heading()).isEqualTo("Songs"));
    }

    @Test @Happy @P3
    @DisplayName("UT-NAV-01-H6 Skip link")
    void skipLink() {
        browser.signInAs(fresh.user(), "/");
        HomePage home = new HomePage(browser);
        home.waitForHeading();
        browser.script("document.activeElement?.blur()");
        home.pressKey(Keys.TAB);
        eventually(() -> assertThat(browser.script("return document.activeElement?.textContent?.trim()")).isEqualTo("Skip to content"));
        home.pressKey(Keys.ENTER);
        eventually(() -> assertThat(browser.script("return document.activeElement?.id")).isEqualTo("main"));
    }
}
