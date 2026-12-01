package com.oggmont.runlist.uitests.profile;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.ProfilePage;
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

@Area.Prof
@DisplayName("UT-PROF-01 My profile")
class MyProfileTest extends UiTest {

    private ProfilePage ownProfile(TestUser me) {
        browser.signInAs(me, "/u/" + me.username());
        ProfilePage page = new ProfilePage(browser);
        page.waitForHeading();
        return page;
    }

    @Test @Happy @P1
    @DisplayName("UT-PROF-01-H1 My profile")
    void myProfile() {
        TestUser owner = data.owner();
        ProfilePage page = ownProfile(owner);
        eventually(() -> assertThat(page.heading()).isEqualTo("Ana García"));
        assertThat(page.avatar()).isEqualTo("AG");
        assertThat(page.handle()).isEqualTo("@" + owner.username() + " · Mexico");
        assertThat(page.editProfileDisabled()).isEqualTo("true");
        assertThat(page.hint()).isEqualTo("Coming after v1");
        eventually(() -> assertThat(page.favoritesCount()).isEqualTo("1 of 5 · public, A–Z"));
        assertThat(page.favorites().card("Shown " + run).meta()).isEqualTo("by you · 3 songs");
        assertThat(page.favorites().emptySlots()).isEqualTo(4);
    }

    @Test @Happy @P2
    @DisplayName("UT-PROF-01-H2 No country")
    void noCountry() {
        ProfilePage page = ownProfile(data.stranger());
        eventually(() -> assertThat(page.handle()).isEqualTo("@" + data.stranger().username()));
    }

    @Test @Happy @P2
    @DisplayName("UT-PROF-01-H3 Unfavorite from my profile")
    void unfavoriteFromMyProfile() {
        TestUser me = fresh.user();
        me.favorite(me.playlist("Mine " + run));
        ProfilePage page = ownProfile(me);
        eventually(() -> assertThat(page.favorites().emptySlots()).isEqualTo(4));
        page.clickHeart("Remove Mine " + run + " from favorites");
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Mine " + run + " is now private"));
        assertThat(page.toast().hasUndo()).isTrue();
        eventually(() -> assertThat(page.favorites().emptySlots()).as("an empty slot takes its place").isEqualTo(5));
    }

    @Test @Empty @P2
    @DisplayName("UT-PROF-01-E1 No favorites")
    void noFavorites() {
        ProfilePage page = ownProfile(fresh.user());
        eventually(() -> assertThat(page.favoritesCount()).isEqualTo("0 of 5 · public, A–Z"));
        assertThat(page.favorites().emptySlots()).isEqualTo(5);
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-PROF-01-R1 Profile fails")
    void profileFails() {
        ProfilePage page = ownProfile(fresh.user());
        browser.network().block("*/api/v1/users/*");
        browser.reload();
        eventually(Eventually.FAILURE_STATE, () -> assertThat(page.states().errorMessage()).isEqualTo("Couldn't load this profile."));
        assertThat(page.states().hasTryAgain()).isTrue();
    }
}
