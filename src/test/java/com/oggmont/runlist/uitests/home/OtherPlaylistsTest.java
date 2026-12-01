package com.oggmont.runlist.uitests.home;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.components.PlaylistFormDialog;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Home
@DisplayName("UT-HOME-05 Your other playlists")
class OtherPlaylistsTest extends UiTest {

    @Test @Happy @P1
    @DisplayName("UT-HOME-05-H1 Non-favorites, newest first")
    void nonFavoritesNewestFirst() {
        TestUser me = fresh.user();
        me.playlist("First " + run);
        me.playlist("Second " + run);
        me.favorite(me.playlist("Third " + run));
        browser.signInAs(me, "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.mineCount()).isEqualTo("3 of 20"));
        eventually(() -> assertThat(home.mine().names()).containsExactly("Second " + run, "First " + run));
        eventually(() -> assertThat(home.favorites().has("Third " + run)).as("Third is under favorites").isTrue());
        assertThat(home.hasMineNote()).isTrue();
    }

    @Test @Happy @P2
    @DisplayName("UT-HOME-05-H2 Public because someone else has it")
    void publicBecauseSomeoneElseHasIt() {
        TestUser me = fresh.user();
        TestUser other = fresh.user("Diego Ramos");
        Playlist liked = me.playlist("Liked " + run, data.catalog().t1(), data.catalog().t2());
        me.favorite(liked);
        other.favorite(liked);
        me.unfavorite(liked);
        browser.signInAs(me, "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.mine().card("Liked " + run).meta()).isEqualTo("2 songs · Public · 1 favorite"));
    }

    @Test @Happy @P2
    @DisplayName("UT-HOME-05-H3 Open one")
    void openOne() {
        TestUser me = fresh.user();
        Playlist first = me.playlist("First " + run);
        browser.signInAs(me, "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.mine().has("First " + run)).isTrue());
        home.mine().open("First " + run);
        browser.waitForPath(first.path());
    }

    @Test @Empty @P2
    @DisplayName("UT-HOME-05-E1 No other playlists")
    void noOtherPlaylists() {
        browser.signInAs(fresh.user(), "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.mineState().emptyTitle()).isEqualTo("No other playlists"));
        assertThat(home.mineState().emptyText()).isEqualTo("Make one with New playlist.");
        home.clickMineNewPlaylist();
        eventually(() -> assertThat(PlaylistFormDialog.create(browser).isOpen()).isTrue());
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-HOME-05-R1 Fails")
    void fails() {
        browser.signInAs(fresh.user(), "/");
        HomePage home = new HomePage(browser);
        home.waitForHeading();
        browser.network().block("*/api/v1/me/playlists*");
        browser.reload();
        eventually(Eventually.FAILURE_STATE, () -> assertThat(home.mineState().errorMessage()).isEqualTo("Couldn't load this."));
        assertThat(home.mineState().hasTryAgain()).isTrue();
        eventually(() -> assertThat(home.songs().rowCount()).isEqualTo(6));
    }
}
