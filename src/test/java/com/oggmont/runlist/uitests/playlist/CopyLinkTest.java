package com.oggmont.runlist.uitests.playlist;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.RoleCheck;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Pl
@DisplayName("UT-PL-04 Copy link")
class CopyLinkTest extends UiTest {

    @Test @Happy @P1
    @DisplayName("UT-PL-04-H1 Copy a public playlist's link")
    void copyAPublicPlaylistsLink() {
        String url = config.uiUrl() + data.plPublic().path();
        boolean granted = browser.network().grantClipboard(config.uiUrl());
        browser.signInAs(data.stranger(), data.plPublic().path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo("Shown " + run));
        page.clickCopyLink();
        eventually(() -> assertThat(page.toast().message()).isNotBlank());
        String message = page.toast().message();
        if (message.equals("Link copied")) {
            assertThat(granted).isTrue();
            Object clipboard = browser.asyncScript("navigator.clipboard.readText().then(arguments[0], () => arguments[0](null))");
            assertThat(clipboard).isEqualTo(url);
        } else {
            // Without clipboard access the app shows the link instead.
            assertThat(message).isEqualTo("Copy this link: " + url);
        }
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-04-H2 The link works signed out")
    void theLinkWorksSignedOut() {
        browser.signInAs(data.stranger(), data.plPublic().path());
        PlaylistPage page = new PlaylistPage(browser);
        page.waitSettled();
        page.forgetSession();
        browser.openUrl(config.uiUrl() + data.plPublic().path());
        eventually(() -> assertThat(page.guestHeader().hasLogIn()).isTrue());
        eventually(() -> assertThat(page.heading()).isEqualTo("Shown " + run));
        eventually(() -> assertThat(page.songs("Shown " + run).rowCount()).isEqualTo(3));
    }

    @Test @RoleCheck @P2
    @DisplayName("UT-PL-04-F1 Private can't be shared")
    void privateCantBeShared() {
        browser.signInAs(data.owner(), data.plPrivate().path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.copyLinkDisabled()).isEqualTo("true"));
        assertThat(page.copyLinkTitle()).isEqualTo("Private playlists can't be shared.");
        page.clickCopyLink();
        Eventually.stays(Duration.ofMillis(1500), () -> assertThat(page.toast().isShown()).as("no toast").isFalse());
    }
}
