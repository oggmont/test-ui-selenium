package com.oggmont.runlist.uitests.home;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Mock;
import com.oggmont.runlist.uitests.support.tags.P3;
import java.util.regex.Pattern;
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
@DisplayName("UT-HOME-04 Playlists to discover")
class DiscoverShelfTest extends UiTest {

    private HomePage home() {
        browser.signInAs(fresh.user(), "/");
        return new HomePage(browser);
    }

    @Test @Happy @P1
    @DisplayName("UT-HOME-04-H1 Other people's public playlists")
    void otherPeoplesPublicPlaylists() {
        HomePage home = home();
        eventually(() -> assertThat(home.discover().count()).isBetween(1, 4));
        assertThat(home.discover().cards()).allSatisfy(card -> {
            assertThat(card.meta()).doesNotStartWith("by you");
            assertThat(card.heartPressed()).as("not one of my favorites").isEqualTo("false");
        });
    }

    @Test @Happy @P2
    @DisplayName("UT-HOME-04-H2 See all")
    void seeAll() {
        home().seeAllDiscover();
        browser.waitForPath("/discover");
    }

    @Test @Happy @P2
    @DisplayName("UT-HOME-04-H3 Open one")
    void openOne() {
        HomePage home = home();
        eventually(() -> assertThat(home.discover().count()).isPositive());
        String name = home.discover().openFirst();
        browser.waitForPath(Pattern.compile("/playlists/\\d+"));
        eventually(() -> assertThat(new PlaylistPage(browser).heading()).isEqualTo(name));
    }

    @Test @Empty @Mock @P3
    @DisplayName("UT-HOME-04-E1 Nothing left to discover")
    void nothingLeftToDiscover() {
        browser.network().mockJson("/api/v1/playlists/random", 200, "{\"items\":[],\"limit\":4,\"offset\":0,\"total\":0}");
        HomePage home = home();
        eventually(() -> assertThat(home.discoverState().emptyTitle()).isEqualTo("You've favorited everything we found"));
        assertThat(home.discoverState().emptyText()).isEqualTo("Check back later.");
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-HOME-04-R1 Fails")
    void fails() {
        HomePage home = home();
        home.waitForHeading();
        browser.network().block("*/api/v1/playlists/random*");
        browser.reload();
        eventually(Eventually.FAILURE_STATE, () -> assertThat(home.discoverState().errorMessage()).isEqualTo("Couldn't load this."));
        assertThat(home.discoverState().hasTryAgain()).isTrue();
        eventually(() -> assertThat(home.songs().rowCount()).isEqualTo(6));
        assertThat(home.favoritesState().hasError()).as("in this section only").isFalse();
    }
}
