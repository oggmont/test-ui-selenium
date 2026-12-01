package com.oggmont.runlist.uitests.playlist;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.LoginPage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.components.LoginPromptDialog;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.KnownIssue;
import com.oggmont.runlist.uitests.support.tags.NotFound;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.RoleCheck;
import com.oggmont.runlist.uitests.support.tags.Unauth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Pl
@DisplayName("UT-PL-03 Playlist page signed out")
class SignedOutViewTest extends UiTest {

    private PlaylistPage onPublic() {
        PlaylistPage page = new PlaylistPage(browser).open(data.plPublic().id());
        eventually(() -> assertThat(page.heading()).isEqualTo("Shown " + run));
        return page;
    }

    private LoginPromptDialog favoriteAsksToLogIn(PlaylistPage page) {
        page.clickFavorite();
        LoginPromptDialog prompt = new LoginPromptDialog(browser);
        eventually(() -> assertThat(prompt.isOpen()).isTrue());
        return prompt;
    }

    @Test @Happy @P1
    @DisplayName("UT-PL-03-H1 A shared link works")
    void aSharedLinkWorks() {
        PlaylistPage page = onPublic();
        assertThat(page.guestHeader().hasLogIn()).as("guest header").isTrue();
        assertThat(page.badge()).isEqualTo("Playlist");
        eventually(() -> assertThat(page.songs("Shown " + run).rowCount()).isEqualTo(3));
        assertThat(page.hasFavorite()).isTrue();
        assertThat(page.hasCopyLink()).isTrue();
    }

    @Test @RoleCheck @P2
    @DisplayName("UT-PL-03-F1 No signed-in actions")
    void noSignedInActions() {
        PlaylistPage page = onPublic();
        eventually(() -> assertThat(page.songs("Shown " + run).rowCount()).isEqualTo(3));
        assertThat(page.hasButtonStarting("Add ")).as("no Add on rows").isFalse();
        assertThat(page.hasEditDetails()).isFalse();
        assertThat(page.hasButtonStarting("More for ")).isFalse();
    }

    @Test @Unauth @P2
    @DisplayName("UT-PL-03-U1 Favorite asks to log in")
    void favoriteAsksToLogIn() {
        LoginPromptDialog prompt = favoriteAsksToLogIn(onPublic());
        assertThat(prompt.text()).contains("Favorites appear on your profile. You can keep up to 5.");
        assertThat(prompt.hasLink("Sign up")).isTrue();
        assertThat(prompt.hasLink("Log in")).isTrue();
    }

    @Test @Unauth @P2 @KnownIssue("F-02")
    @DisplayName("UT-PL-03-U2 Log in comes back here")
    void logInComesBackHere() {
        TestUser me = fresh.user();
        PlaylistPage page = onPublic();
        favoriteAsksToLogIn(page).clickLogIn();
        browser.waitForPath("/login");
        new LoginPage(browser).logIn(me.username(), me.password());
        browser.waitForPath(data.plPublic().path());
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorite"));
        assertThat(page.favoritePressed()).as("logging in didn't favorite").isEqualTo("false");
    }

    @Test @Unauth @P2
    @DisplayName("UT-PL-03-U3 Close the dialog")
    void closeTheDialog() {
        PlaylistPage page = onPublic();
        LoginPromptDialog prompt = favoriteAsksToLogIn(page);
        page.pressKey(org.openqa.selenium.Keys.ESCAPE);
        eventually(() -> assertThat(prompt.isOpen()).isFalse());
        assertThat(page.favoritePressed()).isEqualTo("false");
    }

    @Test @NotFound @P2
    @DisplayName("UT-PL-03-N1 Private")
    void privatePlaylist() {
        PlaylistPage page = new PlaylistPage(browser).open(data.plPrivate().id());
        eventually(() -> assertThat(page.isNotFound()).isTrue());
        assertThat(page.hasLink("Go to Home")).as("no Go to Home button").isFalse();
    }
}
