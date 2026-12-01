package com.oggmont.runlist.uitests.nav;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.components.GuestHeader;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.pages.components.TabBar;
import com.oggmont.runlist.uitests.support.browser.Viewport;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Nav
@DisplayName("UT-NAV-03 Public routes when signed out")
class PublicRoutesTest extends UiTest {

    private GuestHeader onPublicPlaylist() {
        PlaylistPage page = new PlaylistPage(browser).open(data.plPublic().id());
        eventually(() -> assertThat(page.heading()).isEqualTo(data.plPublic().name()));
        return page.guestHeader();
    }

    @Test @Happy @P1
    @DisplayName("UT-NAV-03-H1 Guest header on a public page")
    void guestHeaderOnAPublicPage() {
        GuestHeader guest = onPublicPlaylist();
        assertThat(guest.hasLogo()).isTrue();
        assertThat(guest.hasLogIn()).isTrue();
        assertThat(guest.hasSignUp()).isTrue();
        Header header = new Header(browser);
        assertThat(header.hasNav()).as("no Main nav").isFalse();
        assertThat(header.hasNewPlaylist()).as("no New playlist").isFalse();
        assertThat(new TabBar(browser).isPresent()).as("no tab bar").isFalse();
        browser.setViewport(Viewport.PHONE);
        eventually(() -> assertThat(guest.isLogInShown()).isTrue());
        assertThat(new TabBar(browser).isPresent()).as("no tab bar at phone width either").isFalse();
    }

    @Test @Happy @P2
    @DisplayName("UT-NAV-03-H2 Guest header links")
    void guestHeaderLinks() {
        onPublicPlaylist().clickSignUp();
        browser.waitForPath("/signup");
    }

    @Test @Happy @P2
    @DisplayName("UT-NAV-03-H3 Logo goes to Login")
    void logoGoesToLogin() {
        onPublicPlaylist().clickLogo();
        browser.waitForPath("/login");
    }
}
