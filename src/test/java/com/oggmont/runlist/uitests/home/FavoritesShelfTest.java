package com.oggmont.runlist.uitests.home;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.components.CardList;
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
@DisplayName("UT-HOME-02 Your favorites")
class FavoritesShelfTest extends UiTest {

    private HomePage home(TestUser me) {
        browser.signInAs(me, "/");
        return new HomePage(browser);
    }

    @Test @Happy @P1
    @DisplayName("UT-HOME-02-H1 Favorites A–Z, then empty slots")
    void favoritesAtoZThenEmptySlots() {
        TestUser me = fresh.user();
        Playlist zulu = me.playlist("Zulu " + run);
        me.favorite(zulu);
        me.favorite(data.plPublic());
        HomePage home = home(me);
        eventually(() -> assertThat(home.favoritesCount()).isEqualTo("2 of 5 · public, A–Z"));
        CardList cards = home.favorites();
        eventually(() -> assertThat(cards.names()).containsExactly("Shown " + run, "Zulu " + run));
        assertThat(cards.card("Shown " + run).meta()).isEqualTo("by Ana García · 3 songs");
        assertThat(cards.card("Zulu " + run).meta()).isEqualTo("by you · 0 songs");
        assertThat(cards.emptySlots()).isEqualTo(3);
        assertThat(cards.card("Shown " + run).heartPressed()).isEqualTo("true");
        assertThat(cards.card("Zulu " + run).heartPressed()).isEqualTo("true");
    }

    @Test @Happy @P2
    @DisplayName("UT-HOME-02-H2 An empty slot goes to Discover")
    void anEmptySlotGoesToDiscover() {
        HomePage home = home(fresh.user());
        eventually(() -> assertThat(home.favorites().emptySlots()).isEqualTo(5));
        home.favorites().clickEmptySlot();
        browser.waitForPath("/discover");
    }

    @Test @Happy @P2
    @DisplayName("UT-HOME-02-H3 Unfavorite from the shelf")
    void unfavoriteFromTheShelf() {
        TestUser me = fresh.user();
        me.favorite(data.plPublic());
        HomePage home = home(me);
        home.clickHeart("Remove Shown " + run + " from favorites");
        eventually(() -> assertThat(home.toast().message()).isEqualTo("Removed Shown " + run + " from favorites"));
        assertThat(home.toast().hasUndo()).isTrue();
        eventually(() -> assertThat(home.favoritesCount()).contains("0 of 5"));
        eventually(() -> assertThat(home.favorites().emptySlots()).isEqualTo(5));
    }

    @Test @Empty @P2
    @DisplayName("UT-HOME-02-E1 New user")
    void newUser() {
        HomePage home = home(fresh.user());
        eventually(() -> assertThat(home.favoritesCount()).isEqualTo("0 of 5 · public, A–Z"));
        eventually(() -> assertThat(home.favoritesNote())
                .isEqualTo("Favorite up to 5 playlists. They're public and appear on your profile."));
        assertThat(home.favorites().emptySlots()).isEqualTo(5);
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-HOME-02-R1 Favorites fail")
    void favoritesFail() {
        HomePage home = home(fresh.user());
        home.waitForHeading();
        browser.network().block("*/api/v1/me/following/playlists*");
        browser.reload();
        eventually(Eventually.FAILURE_STATE, () -> assertThat(home.favoritesState().errorMessage()).isEqualTo("Couldn't load this."));
        assertThat(home.favoritesState().hasTryAgain()).isTrue();
        eventually(() -> assertThat(home.songs().rowCount()).as("Songs for you still has 6 rows").isEqualTo(6));
    }
}
