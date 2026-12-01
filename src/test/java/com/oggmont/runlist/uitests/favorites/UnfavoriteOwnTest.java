package com.oggmont.runlist.uitests.favorites;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Fav
@DisplayName("UT-FAV-02 Unfavorite your own playlist")
class UnfavoriteOwnTest extends UiTest {

    private TestUser me;
    private Playlist mine;

    private String name() {
        return "Mine " + run;
    }

    private void ownFavorited() {
        me = fresh.user();
        mine = me.playlist(name());
        me.favorite(mine);
    }

    private PlaylistPage open() {
        browser.signInAs(me, mine.path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorited"));
        return page;
    }

    @Test @Happy @P1
    @DisplayName("UT-FAV-02-H1 Nobody else has it: private")
    void nobodyElseHasItPrivate() {
        ownFavorited();
        PlaylistPage page = open();
        page.clickFavorite();
        eventually(() -> assertThat(page.toast().message()).isEqualTo(name() + " is now private"));
        assertThat(page.hasConfirmation()).as("no confirmation").isFalse();
        assertThat(page.toast().hasUndo()).isTrue();
        eventually(() -> assertThat(page.badge()).isEqualTo("Private playlist · only you"));
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-02-H2 Undo")
    void undo() {
        ownFavorited();
        PlaylistPage page = open();
        page.clickFavorite();
        eventually(() -> assertThat(page.toast().message()).isEqualTo(name() + " is now private"));
        page.toast().clickUndo();
        eventually(() -> assertThat(page.toast().message()).isEqualTo(name() + " is now public and on your profile · 1 of 5"));
        eventually(() -> assertThat(page.badge()).isEqualTo("Public playlist · on your profile"));
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-02-H3 Private means not found for others")
    void privateMeansNotFoundForOthers() {
        ownFavorited();
        PlaylistPage page = open();
        page.clickFavorite();
        eventually(() -> assertThat(page.badge()).isEqualTo("Private playlist · only you"));
        page.forgetSession();
        page.open(mine.id());
        eventually(() -> assertThat(page.isNotFound()).isTrue());
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-02-H4 Someone else has it: stays public")
    void someoneElseHasItStaysPublic() {
        ownFavorited();
        fresh.user("Diego Ramos").favorite(mine);
        PlaylistPage page = open();
        page.clickFavorite();
        eventually(() -> assertThat(page.toast().message())
                .isEqualTo(name() + " left your profile. It stays public while 1 person has it as a favorite."));
        eventually(() -> assertThat(page.badge()).isEqualTo("Public playlist · in 1 person's favorites"));
        assertThat(page.hasConfirmation()).isFalse();
    }
}
