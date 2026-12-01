package com.oggmont.runlist.uitests.playlist;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.components.ConfirmDialog;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Pl
@DisplayName("UT-PL-06 Delete a playlist")
class DeletePlaylistTest extends UiTest {

    private TestUser me;
    private TestUser other;
    private Playlist doomed;
    private PlaylistPage page;

    private String name() {
        return "Doomed " + run;
    }

    /** fresh's {@code Doomed {run}} (3 songs), open; with {@code fan}, someone else has it as a favorite. */
    private ConfirmDialog openConfirmation(boolean fan) {
        me = fresh.user();
        doomed = me.playlist(name(), data.catalog().t123(), null);
        if (fan) {
            other = fresh.user("Diego Ramos");
            me.favorite(doomed);
            other.favorite(doomed);
            me.unfavorite(doomed);
        }
        browser.signInAs(me, doomed.path());
        page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo(name()));
        page.headerMenu(name(), "Delete playlist");
        ConfirmDialog confirm = new ConfirmDialog(browser, "Delete " + name() + "?");
        eventually(() -> assertThat(confirm.isOpen()).isTrue());
        return confirm;
    }

    @Test @Happy @P1
    @DisplayName("UT-PL-06-H1 Delete")
    void delete() {
        ConfirmDialog confirm = openConfirmation(false);
        assertThat(confirm.text()).contains("Its 3 songs are removed from it. This can't be undone.");
        confirm.click("Delete playlist");
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Deleted " + name()));
        browser.waitForPath("/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.mineState().emptyTitle()).isEqualTo("No other playlists"));
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-06-H2 Cancel")
    void cancel() {
        ConfirmDialog confirm = openConfirmation(false);
        confirm.click("Cancel");
        eventually(() -> assertThat(confirm.isOpen()).isFalse());
        assertThat(page.heading()).isEqualTo(name());
        assertThat(me.getPlaylist(doomed.id()).path("name").asString()).as("nothing deleted").isEqualTo(name());
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-06-H3 Others will lose it")
    void othersWillLoseIt() {
        ConfirmDialog confirm = openConfirmation(true);
        assertThat(confirm.text()).contains("1 other person has it in their favorites and will lose it.");
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-06-H4 The link is dead afterwards")
    void theLinkIsDeadAfterwards() {
        openConfirmation(false).click("Delete playlist");
        browser.waitForPath("/");
        page.open(doomed.id());
        eventually(() -> assertThat(page.isNotFound()).isTrue());
    }

    @Test @Happy @P3
    @DisplayName("UT-PL-06-H5 Gone from a fan's favorites")
    void goneFromAFansFavorites() {
        openConfirmation(true).click("Delete playlist");
        browser.waitForPath("/");
        browser.signInAs(other, "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.favoritesCount()).contains("0 of 5"));
        assertThat(home.favorites().has(name())).isFalse();
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-PL-06-R1 Fails")
    void fails() {
        ConfirmDialog confirm = openConfirmation(false);
        browser.network().block("*/api/v1/playlists/" + doomed.id());
        confirm.click("Delete playlist");
        eventually(() -> assertThat(page.toast().message()).startsWith("Couldn't delete " + name() + "."));
        assertThat(browser.path()).as("still on the page").isEqualTo(doomed.path());
    }
}
