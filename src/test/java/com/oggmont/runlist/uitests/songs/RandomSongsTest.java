package com.oggmont.runlist.uitests.songs;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static com.oggmont.runlist.uitests.support.wait.Eventually.stays;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Song
@DisplayName("UT-SONG-01 Random songs")
class RandomSongsTest extends UiTest {

    private SongsPage songs() {
        browser.signInAs(fresh.user(), "/songs");
        SongsPage page = new SongsPage(browser);
        eventually(() -> assertThat(page.random().rowCount()).isEqualTo(20));
        return page;
    }

    private static List<Integer> range(int n) {
        return IntStream.rangeClosed(1, n).boxed().toList();
    }

    @Test @Happy @P1
    @DisplayName("UT-SONG-01-H1 Twenty random songs")
    void twentyRandomSongs() {
        SongsPage page = songs();
        assertThat(page.heading()).isEqualTo("Songs");
        assertThat(page.hasIntro()).isTrue();
        assertThat(page.random().headers()).containsExactly("#", "Title", "Artist", "Album", "Time");
        assertThat(page.random().numbers()).isEqualTo(range(20));
        assertThat(page.random().rows()).allSatisfy(r -> assertThat(r.buttons()).anyMatch(b -> b.startsWith("Add ")));
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-01-H2 Load more")
    void loadMore() {
        SongsPage page = songs();
        page.loadMore();
        eventually(() -> assertThat(page.random().rowCount()).isEqualTo(40));
        assertThat(page.random().numbers()).isEqualTo(range(40));
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-01-H3 Shuffle")
    void shuffle() {
        SongsPage page = songs();
        List<String> before = page.random().titles();
        List<String> after = before;
        for (int attempt = 0; attempt < 2 && after.equals(before); attempt++) {
            page.shuffle();
            eventually(() -> assertThat(page.random().titles()).hasSize(20).isNotEqualTo(before));
            after = page.random().titles();
        }
        assertThat(after).as("a different set").isNotEqualTo(before);
        assertThat(browser.path()).isEqualTo("/songs");
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-SONG-01-R1 Fails")
    void fails() {
        SongsPage page = songs();
        browser.network().block("*/api/v1/tracks/random*");
        browser.reload();
        eventually(Eventually.FAILURE_STATE, () -> assertThat(page.states().errorMessage()).isEqualTo("Couldn't load songs."));
        browser.network().unblock();
        page.states().tryAgain();
        eventually(() -> assertThat(page.random().rowCount()).isEqualTo(20));
    }
}
