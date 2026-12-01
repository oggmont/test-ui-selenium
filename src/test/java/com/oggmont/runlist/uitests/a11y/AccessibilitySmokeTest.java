package com.oggmont.runlist.uitests.a11y;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.LoginPage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.pages.components.CardList;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.pages.components.LoginPromptDialog;
import com.oggmont.runlist.uitests.pages.components.PlaylistFormDialog;
import com.oggmont.runlist.uitests.pages.components.ReplaceDialog;
import com.oggmont.runlist.uitests.support.a11y.Axe;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.KnownIssue;
import com.oggmont.runlist.uitests.support.tags.P3;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.Keys;

/** axe-core on each screen and open dialog; no serious or critical violations (WCAG 2.2 AA). */
@Area.A11y
@DisplayName("UT-A11Y-01 Accessibility smoke")
class AccessibilitySmokeTest extends UiTest {

    @ParameterizedTest(name = "UT-A11Y-01-H1 No serious violations [{0}]")
    @EnumSource(value = Screens.class, names = {"LOGIN", "SIGNUP"})
    @Happy @P3
    @DisplayName("UT-A11Y-01-H1 No serious violations")
    void noSeriousViolationsSignedOut(Screens screen) {
        screen.open(browser, data, fresh);
        List<String> violations = Axe.seriousViolations(browser, screen.toString());
        assertThat(violations).as(String.join("\n", violations)).isEmpty();
    }

    /** Signed in, the header's Account menu button fails label-in-name (F-04); avatar colors may fail contrast (F-05). */
    @ParameterizedTest(name = "UT-A11Y-01-H1 No serious violations [{0}]")
    @EnumSource(value = Screens.class, mode = EnumSource.Mode.EXCLUDE, names = {"LOGIN", "SIGNUP"})
    @Happy @P3 @KnownIssue("F-04")
    @DisplayName("UT-A11Y-01-H1 No serious violations")
    void noSeriousViolationsSignedIn(Screens screen) {
        screen.open(browser, data, fresh);
        List<String> violations = Axe.seriousViolations(browser, screen.toString());
        assertThat(violations).as(String.join("\n", violations)).isEmpty();
    }

    @ParameterizedTest(name = "UT-A11Y-01-H1 No serious violations [dialog {0}]")
    @ValueSource(strings = {"New playlist", "Edit details", "Replace", "Log in to favorite"})
    @Happy @P3
    @DisplayName("UT-A11Y-01-H1 No serious violations")
    void noSeriousViolationsInDialogs(String dialog) {
        switch (dialog) {
            case "New playlist" -> {
                browser.signInAs(fresh.user(), "/");
                new Header(browser).clickNewPlaylist();
                PlaylistFormDialog.create(browser).waitOpen();
            }
            case "Edit details" -> {
                TestUser me = fresh.user();
                Playlist p = me.playlist("Draft " + run);
                browser.signInAs(me, p.path());
                new PlaylistPage(browser).clickEditDetails();
                PlaylistFormDialog.edit(browser).waitOpen();
            }
            case "Replace" -> {
                TestUser me = fresh.user();
                me.fiveFavorites();
                Playlist f = me.playlist("F " + run);
                browser.signInAs(me, f.path());
                new PlaylistPage(browser).clickFavorite();
                browser.waitUntil(d -> new ReplaceDialog(browser).isOpen());
            }
            default -> {
                PlaylistPage page = new PlaylistPage(browser).open(data.plPublic().id());
                page.clickFavorite();
                browser.waitUntil(d -> new LoginPromptDialog(browser).isOpen());
            }
        }
        // Let the open animation finish before axe measures contrast.
        browser.waitUntil(d -> Boolean.TRUE.equals(browser.script(
                "return document.getAnimations().every((a) => a.playState !== 'running')")));
        // F-05 (avatar contrast) depends on the run's random usernames: reported, not failed here.
        List<String> violations = Axe.seriousViolations(browser, dialog, true);
        assertThat(violations).as(String.join("\n", violations)).isEmpty();
    }

    @Test @Happy @P3
    @DisplayName("UT-A11Y-01-H2 Hearts are named toggles")
    void heartsAreNamedToggles() {
        browser.signInAs(fresh.user(), "/discover");
        CardList cards = new CardList(browser, "Playlists");
        eventually(() -> assertThat(cards.count()).isPositive());
        assertThat(cards.cards()).allSatisfy(card -> {
            assertThat(card.heartTag()).isEqualTo("button");
            assertThat(card.heartPressed()).matches("true|false");
            assertThat(card.heartLabel()).contains(card.name());
        });
    }

    @Test @Happy @P3 @KnownIssue("F-06")
    @DisplayName("UT-A11Y-01-H3 Dialogs trap and return focus")
    void dialogsTrapAndReturnFocus() {
        browser.signInAs(fresh.user(), "/");
        HomePage home = new HomePage(browser);
        home.waitForHeading();
        Header header = home.header();
        header.focusNewPlaylist();
        eventually(() -> assertThat(header.isNewPlaylistFocused()).isTrue());
        home.pressKey(Keys.ENTER);
        PlaylistFormDialog dialog = PlaylistFormDialog.create(browser);
        dialog.waitOpen();
        for (int i = 1; i <= 10; i++) {
            home.pressKey(Keys.TAB);
            assertThat(dialog.hasFocusInside()).as("focus left the dialog after " + i + " Tab").isTrue();
        }
        home.pressKey(Keys.ESCAPE);
        eventually(() -> assertThat(dialog.isOpen()).isFalse());
        eventually(() -> assertThat(header.isNewPlaylistFocused()).as("focus is back on New playlist").isTrue());
    }

    @Test @Happy @P3
    @DisplayName("UT-A11Y-01-H4 Errors are linked")
    void errorsAreLinked() {
        LoginPage login = new LoginPage(browser).open();
        login.submit();
        eventually(() -> assertThat(login.usernameInvalid()).isEqualTo("true"));
        assertThat(login.passwordInvalid()).isEqualTo("true");
        assertThat(login.describedBy("Username or email")).contains("Enter your username or email.");
        assertThat(login.describedBy("Password")).contains("Enter your password.");
    }

    @Test @Happy @P3
    @DisplayName("UT-A11Y-01-H5 Search count is announced")
    void searchCountIsAnnounced() {
        browser.signInAs(fresh.user(), "/songs");
        SongsPage songs = new SongsPage(browser);
        songs.search("come together");
        eventually(() -> assertThat(songs.status()).hasValueSatisfying(s -> assertThat(s).containsPattern("songs? match")));
        assertThat(songs.statusRole()).isEqualTo("status");
    }
}
