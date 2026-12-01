package com.oggmont.runlist.uitests.favorites;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Fav
@DisplayName("UT-FAV-04 Unfavorite someone else's playlist")
class UnfavoriteOthersTest extends UiTest {

    private PlaylistPage unfavoriteShown() {
        TestUser me = fresh.user();
        me.favorite(data.plPublic());
        browser.signInAs(me, data.plPublic().path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorited"));
        page.clickFavorite();
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Removed Shown " + run + " from favorites"));
        return page;
    }

    @Test @Happy @P1
    @DisplayName("UT-FAV-04-H1 Unfavorite")
    void unfavorite() {
        PlaylistPage page = unfavoriteShown();
        assertThat(page.hasConfirmation()).as("no confirmation").isFalse();
        assertThat(page.toast().hasUndo()).isTrue();
        eventually(() -> assertThat(page.favoritePressed()).isEqualTo("false"));
        assertThat(browser.path()).as("still on the page").isEqualTo(data.plPublic().path());
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-04-H2 Undo")
    void undo() {
        PlaylistPage page = unfavoriteShown();
        page.toast().clickUndo();
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorited"));
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Added Shown " + run + " to favorites · 1 of 5"));
    }
}
