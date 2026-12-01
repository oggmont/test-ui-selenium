package com.oggmont.runlist.uitests.profile;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.ProfilePage;
import com.oggmont.runlist.uitests.pages.components.LoginPromptDialog;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.NotFound;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.RoleCheck;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Prof
@DisplayName("UT-PROF-02 Someone else's profile")
class OtherProfileTest extends UiTest {

    private List<String> fanFavorites() {
        return List.of("Fanned " + run, "Shown " + run);
    }

    private ProfilePage fanAsStranger() {
        browser.signInAs(data.stranger(), "/u/" + data.fan().username());
        ProfilePage page = new ProfilePage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo("Ben Carter"));
        return page;
    }

    @Test @Happy @P1
    @DisplayName("UT-PROF-02-H1 Their favorites, A–Z")
    void theirFavoritesAtoZ() {
        ProfilePage page = fanAsStranger();
        eventually(() -> assertThat(page.favoritesCount()).isEqualTo("public, A–Z"));
        eventually(() -> assertThat(page.favorites().names()).containsExactlyElementsOf(fanFavorites()));
        assertThat(page.favorites().cards()).allSatisfy(c -> assertThat(c.meta()).startsWith("by Ana García · "));
        assertThat(page.favorites().emptySlots()).isZero();
    }

    @Test @Happy @P2
    @DisplayName("UT-PROF-02-H2 Favorites are public to everyone")
    void favoritesArePublicToEveryone() {
        browser.signInAs(data.fan(), "/u/" + data.fan().username());
        ProfilePage own = new ProfilePage(browser);
        eventually(() -> assertThat(own.favorites().names()).hasSize(2));
        List<String> asFan = own.favorites().names();
        ProfilePage page = fanAsStranger();
        eventually(() -> assertThat(page.favorites().names()).isEqualTo(asFan));
        assertThat(asFan).containsExactlyElementsOf(fanFavorites());
    }

    @Test @Happy @P2
    @DisplayName("UT-PROF-02-H3 Open a favorite")
    void openAFavorite() {
        ProfilePage page = fanAsStranger();
        eventually(() -> assertThat(page.favorites().has("Fanned " + run)).isTrue());
        page.favorites().open("Fanned " + run);
        browser.waitForPath(data.plFanned().path());
    }

    @Test @Happy @P2
    @DisplayName("UT-PROF-02-H4 Signed out")
    void signedOut() {
        ProfilePage page = new ProfilePage(browser).open(data.fan().username());
        eventually(() -> assertThat(page.heading()).isEqualTo("Ben Carter"));
        assertThat(page.guestHeader().hasLogIn()).isTrue();
        eventually(() -> assertThat(page.favorites().names()).containsExactlyElementsOf(fanFavorites()));
        page.favorites().clickHeart("Shown " + run);
        eventually(() -> assertThat(new LoginPromptDialog(browser).isOpen()).isTrue());
    }

    @Test @RoleCheck @P2
    @DisplayName("UT-PROF-02-F1 No owner controls")
    void noOwnerControls() {
        ProfilePage page = fanAsStranger();
        eventually(() -> assertThat(page.favorites().count()).isEqualTo(2));
        assertThat(page.hasEditProfile()).isFalse();
        assertThat(page.hasLogOut()).isFalse();
        assertThat(page.favorites().emptySlots()).isZero();
    }

    @Test @Empty @P2
    @DisplayName("UT-PROF-02-E1 No favorites")
    void noFavorites() {
        browser.signInAs(data.fan(), "/u/" + data.stranger().username());
        ProfilePage page = new ProfilePage(browser);
        eventually(() -> assertThat(page.states().emptyTitle()).isEqualTo("Kenji hasn't picked any favorites yet"));
    }

    @Test @NotFound @P2
    @DisplayName("UT-PROF-02-N1 No such person")
    void noSuchPerson() {
        browser.signInAs(data.stranger(), "/u/" + data.missingUsername());
        ProfilePage page = new ProfilePage(browser);
        eventually(() -> assertThat(page.states().emptyTitle()).isEqualTo("There's no one called @" + data.missingUsername() + " here."));
    }
}
