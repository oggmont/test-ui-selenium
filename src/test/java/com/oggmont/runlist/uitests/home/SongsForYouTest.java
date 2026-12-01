package com.oggmont.runlist.uitests.home;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.components.SongTable;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import java.util.List;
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
@DisplayName("UT-HOME-03 Songs for you")
class SongsForYouTest extends UiTest {

    private HomePage home() {
        browser.signInAs(fresh.user(), "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.songs().rowCount()).isEqualTo(6));
        return home;
    }

    @Test @Happy @P1
    @DisplayName("UT-HOME-03-H1 Six random songs")
    void sixRandomSongs() {
        List<SongTable.Row> rows = home().songs().rows();
        assertThat(rows).hasSize(6).allSatisfy(row -> {
            assertThat(row.title()).isNotBlank();
            assertThat(row.artist()).isNotNull();
            assertThat(row.album()).isNotNull();
            assertThat(row.time()).matches("\\d+:\\d{2}");
            assertThat(row.buttons()).contains("Add " + row.title() + " to a playlist");
        });
    }

    @Test @Happy @P2
    @DisplayName("UT-HOME-03-H2 Shuffle")
    void shuffle() {
        HomePage home = home();
        List<String> before = home.songs().titles();
        List<String> after = before;
        // The sample is random: retry once if it comes back the same.
        for (int attempt = 0; attempt < 2 && after.equals(before); attempt++) {
            home.shuffleSongs();
            eventually(() -> assertThat(home.songs().busy()).isEqualTo("false"));
            after = home.songs().titles();
        }
        assertThat(after).hasSize(6).as("a new random sample").isNotEqualTo(before);
    }

    @Test @Happy @P2
    @DisplayName("UT-HOME-03-H3 See all")
    void seeAll() {
        home().seeAllSongs();
        browser.waitForPath("/songs");
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-HOME-03-R1 Random songs fail")
    void randomSongsFail() {
        HomePage home = home();
        browser.network().block("*/api/v1/tracks/random*");
        browser.reload();
        eventually(Eventually.FAILURE_STATE, () -> assertThat(home.songsState().errorMessage()).isEqualTo("Couldn't load this."));
        assertThat(home.songsState().hasTryAgain()).isTrue();
        eventually(() -> assertThat(home.favorites().emptySlots()).as("the other sections render").isEqualTo(5));
        eventually(() -> assertThat(home.mineState().emptyTitle()).isEqualTo("No other playlists"));
    }
}
