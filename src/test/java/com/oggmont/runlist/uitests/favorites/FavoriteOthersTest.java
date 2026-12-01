package com.oggmont.runlist.uitests.favorites;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.ProfilePage;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.NotFound;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Fav
@DisplayName("UT-FAV-03 Favorite someone else's playlist")
class FavoriteOthersTest extends UiTest {

    private String shown() {
        return "Shown " + run;
    }

    private PlaylistPage favoriteShown() {
        browser.signInAs(fresh.user(), data.plPublic().path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorite"));
        page.clickFavorite();
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorited"));
        return page;
    }

    @Test @Happy @P1
    @DisplayName("UT-FAV-03-H1 Favorite")
    void favorite() {
        PlaylistPage page = favoriteShown();
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Added " + shown() + " to favorites · 1 of 5"));
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-03-H2 On my Home")
    void onMyHome() {
        favoriteShown();
        HomePage home = new HomePage(browser).open();
        eventually(() -> assertThat(home.favorites().card(shown()).meta()).isEqualTo("by Ana García · 3 songs"));
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-03-H3 From someone's profile")
    void fromSomeonesProfile() {
        browser.signInAs(fresh.user(), "/u/" + data.fan().username());
        ProfilePage profile = new ProfilePage(browser);
        profile.clickHeart("Favorite " + shown());
        eventually(() -> assertThat(profile.favorites().card(shown()).heartPressed()).isEqualTo("true"));
        eventually(() -> assertThat(profile.toast().message()).isEqualTo("Added " + shown() + " to favorites · 1 of 5"));
    }

    @Test @NotFound @P2
    @DisplayName("UT-FAV-03-N1 Became private before the click")
    void becamePrivateBeforeTheClick() {
        TestUser me = fresh.user();
        TestUser owner = fresh.user("Diego Ramos");
        Playlist p = owner.playlist("Brief " + run);
        owner.favorite(p);
        browser.signInAs(me, p.path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo("Brief " + run));
        owner.unfavorite(p);
        page.clickFavorite();
        eventually(() -> assertThat(page.toast().message()).isEqualTo("That playlist is no longer public."));
        eventually(() -> assertThat(page.isNotFound()).isTrue());
    }
}
