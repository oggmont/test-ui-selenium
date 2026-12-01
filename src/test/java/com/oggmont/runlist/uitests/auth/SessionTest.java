package com.oggmont.runlist.uitests.auth;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.LoginPage;
import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.Unauth;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Auth
@DisplayName("UT-AUTH-03 Session")
class SessionTest extends UiTest {

    private SongsPage onSongs(TestUser me) {
        browser.signInAs(me, "/songs");
        SongsPage songs = new SongsPage(browser);
        eventually(() -> assertThat(songs.header().hasAccountMenu()).isTrue());
        return songs;
    }

    @Test @Happy @P1
    @DisplayName("UT-AUTH-03-H1 Reload keeps you signed in")
    void reloadKeepsYouSignedIn() {
        SongsPage songs = onSongs(fresh.user());
        browser.reload();
        eventually(() -> assertThat(songs.heading()).isEqualTo("Songs"));
        assertThat(browser.path()).isEqualTo("/songs");
        eventually(() -> assertThat(songs.header().hasAccountMenu()).isTrue());
    }

    @Test @Happy @P2
    @DisplayName("UT-AUTH-03-H2 No tokens in localStorage")
    void noTokensInLocalStorage() {
        TestUser me = fresh.user();
        new LoginPage(browser).open().logIn(me.username(), me.password());
        browser.waitForPath("/");
        eventually(() -> assertThat(new Header(browser).hasAccountMenu()).isTrue());
        assertThat(browser.localKeys()).noneMatch(k -> k.toLowerCase().contains("token"));
        assertThat(browser.sessionKeys()).filteredOn(k -> k.startsWith("runlist.")).containsExactly(Browser.REFRESH_KEY);
    }

    @Test @Unauth @P2
    @DisplayName("UT-AUTH-03-U1 A new tab starts signed out")
    void aNewTabStartsSignedOut() {
        SongsPage songs = onSongs(fresh.user());
        assertThat(browser.pathInNewTab("/", p -> !p.equals("/"))).as("the new tab").isEqualTo("/login");
        browser.reload();
        eventually(() -> assertThat(songs.header().hasAccountMenu()).as("the first tab").isTrue());
        assertThat(browser.path()).isEqualTo("/songs");
    }

    @Test @Unauth @P2
    @DisplayName("UT-AUTH-03-U2 Ended session")
    void endedSession() {
        onSongs(fresh.user());
        browser.setSessionItem(Browser.REFRESH_KEY, "bogus");
        browser.reload();
        browser.waitForPath("/login");
    }

    @Test @Unauth @P2
    @DisplayName("UT-AUTH-03-U3 Session ends while you work")
    void sessionEndsWhileYouWork() {
        TestUser me = fresh.user();
        onSongs(me);
        TestUser.revoke(browser.sessionItem(Browser.REFRESH_KEY));
        browser.reload();
        browser.waitForPath("/login");
        new LoginPage(browser).logIn(me.username(), me.password());
        browser.waitForPath("/songs");
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-AUTH-03-R1 Session check fails")
    void sessionCheckFails() {
        SongsPage songs = onSongs(fresh.user());
        browser.network().block("*/api/v1/me");
        browser.reload();
        eventually(Eventually.FAILURE_STATE, () -> assertThat(songs.states().errorMessage()).contains("We couldn't check your session."));
        browser.network().unblock();
        songs.states().tryAgain();
        eventually(() -> assertThat(songs.heading()).isEqualTo("Songs"));
        assertThat(browser.path()).isEqualTo("/songs");
    }
}
