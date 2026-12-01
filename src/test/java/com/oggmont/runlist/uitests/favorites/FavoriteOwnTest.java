package com.oggmont.runlist.uitests.favorites;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.ProfilePage;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.browser.CountsRequests;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Fav
@DisplayName("UT-FAV-01 Favorite your own playlist")
class FavoriteOwnTest extends UiTest {

    private TestUser me;
    private Playlist mine;

    private String name() {
        return "Mine " + run;
    }

    private PlaylistPage ownPrivate() {
        me = fresh.user();
        mine = me.playlist(name());
        browser.signInAs(me, mine.path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo(name()));
        return page;
    }

    private PlaylistPage favorited() {
        PlaylistPage page = ownPrivate();
        page.clickFavorite();
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorited"));
        return page;
    }

    @Test @Happy @P1
    @DisplayName("UT-FAV-01-H1 Makes it public")
    void makesItPublic() {
        PlaylistPage page = favorited();
        assertThat(page.favoritePressed()).isEqualTo("true");
        eventually(() -> assertThat(page.toast().message()).isEqualTo(name() + " is now public and on your profile · 1 of 5"));
        eventually(() -> assertThat(page.badge()).isEqualTo("Public playlist · on your profile"));
        assertThat(page.copyLinkDisabled()).as("Copy link enabled").isNull();
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-01-H2 Others can open it now")
    void othersCanOpenItNow() {
        PlaylistPage page = favorited();
        page.forgetSession();
        page.open(mine.id());
        eventually(() -> assertThat(page.guestHeader().hasLogIn()).as("signed out").isTrue());
        eventually(() -> assertThat(page.heading()).isEqualTo(name()));
        assertThat(page.badge()).isEqualTo("Playlist");
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-01-H3 On Home and my profile")
    void onHomeAndMyProfile() {
        favorited();
        HomePage home = new HomePage(browser).open();
        eventually(() -> assertThat(home.favorites().card(name()).meta()).isEqualTo("by you · 0 songs"));
        assertThat(home.favoritesCount()).contains("1 of 5");
        ProfilePage profile = new ProfilePage(browser).open(me.username());
        eventually(() -> assertThat(profile.favorites().card(name()).meta()).isEqualTo("by you · 0 songs"));
        assertThat(profile.favoritesCount()).contains("1 of 5");
    }

    @Test @Happy @P3
    @DisplayName("UT-FAV-01-H4 Double click sends one change")
    @CountsRequests
    void doubleClickSendsOneChange() {
        PlaylistPage page = ownPrivate();
        browser.network().sentRequests(); // start counting from here
        page.toast().startCounting();
        page.doubleClickFavorite();
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorited"));
        eventually(() -> assertThat(page.toast().isShown()).isTrue());
        // A second change would show within this time.
        Eventually.stays(Duration.ofSeconds(1), () -> assertThat(page.favoriteText()).isEqualTo("Favorited"));
        assertThat(browser.network().sentRequests())
                .filteredOn(r -> r.matches("^(PUT|DELETE) .*/api/v1/me/following/playlists/\\d+$"))
                .as("one PUT").hasSize(1);
        assertThat(page.toast().counted()).as("exactly one toast").isEqualTo(1);
    }
}
