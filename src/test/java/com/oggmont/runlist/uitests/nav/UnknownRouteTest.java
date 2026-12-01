package com.oggmont.runlist.uitests.nav;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.NotFoundPage;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.NotFound;
import com.oggmont.runlist.uitests.support.tags.P2;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Nav
@DisplayName("UT-NAV-04 Unknown route")
class UnknownRouteTest extends UiTest {

    private NotFoundPage expectNotFoundPage() {
        NotFoundPage page = new NotFoundPage(browser);
        eventually(() -> assertThat(page.title()).isEqualTo("This page doesn't exist"));
        assertThat(page.text()).isEqualTo("Check the address, or start from Home.");
        return page;
    }

    @Test @NotFound @P2
    @DisplayName("UT-NAV-04-N1 Signed in")
    void signedIn() {
        browser.signInAs(fresh.user(), "/nothing-here");
        expectNotFoundPage().goHome();
        browser.waitForPath("/");
    }

    @Test @NotFound @P2
    @DisplayName("UT-NAV-04-N2 Signed out")
    void signedOut() {
        browser.open("/nothing-here");
        NotFoundPage page = expectNotFoundPage();
        assertThat(page.guestHeader().hasLogIn()).as("guest header").isTrue();
        page.goHome();
        browser.waitForPath("/login");
    }

    @Test @NotFound @P2
    @DisplayName("UT-NAV-04-N3 Deep unknown path")
    void deepUnknownPath() {
        browser.signInAs(fresh.user(), "/playlists/1/extra");
        expectNotFoundPage();
    }
}
