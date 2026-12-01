package com.oggmont.runlist.uitests.songs;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static com.oggmont.runlist.uitests.support.wait.Eventually.stays;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.pages.components.AddMenu;
import com.oggmont.runlist.uitests.support.data.Catalog;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.Invalid;
import com.oggmont.runlist.uitests.support.tags.NotFound;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Song
@DisplayName("UT-SONG-02 Search songs")
class SearchSongsTest extends UiTest {

    private static final String SONG = "Come Together";
    private static final String BAND = "The Beatles";

    private SongsPage songs() {
        browser.signInAs(fresh.user(), "/songs");
        SongsPage page = new SongsPage(browser);
        eventually(() -> assertThat(page.random().rowCount()).isEqualTo(20));
        return page;
    }

    /** H1's steps: type {q_known} and wait for the results. */
    private SongsPage searchKnown() {
        SongsPage page = songs();
        page.search(Catalog.Q_KNOWN);
        browser.waitForPath("/songs?q=come+together");
        eventually(() -> assertThat(page.results().hasRow(SONG, BAND)).isTrue());
        return page;
    }

    @Test @Happy @P1
    @DisplayName("UT-SONG-02-H1 Search as you type")
    void searchAsYouType() {
        SongsPage page = songs();
        page.search(Catalog.Q_KNOWN);
        eventually(Duration.ofSeconds(5), () -> assertThat(browser.path()).isEqualTo("/songs?q=come+together"));
        eventually(() -> assertThat(page.status()).hasValueSatisfying(s ->
                assertThat(s).matches("^(1 song matches|\\d+ songs match) “come together”$")));
        eventually(() -> assertThat(page.results().rows()).anySatisfy(r -> {
            assertThat(r.title()).isEqualTo(SONG);
            assertThat(r.artist()).isEqualTo(BAND);
            assertThat(r.album()).isEqualTo("Abbey Road");
        }));
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-02-H2 Accents and case don't matter")
    void accentsAndCaseDontMatter() {
        SongsPage page = songs();
        page.search(Catalog.Q_ACCENT);
        eventually(() -> assertThat(page.results().rows()).anySatisfy(r -> assertThat(r.artist()).contains("José José")));
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-02-H3 Enter searches at once")
    void enterSearchesAtOnce() {
        SongsPage page = songs();
        page.search(Catalog.Q_KNOWN);
        page.pressEnter();
        eventually(() -> assertThat(page.results().hasRow(SONG, BAND)).isTrue());
        browser.waitForPath("/songs?q=come+together");
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-02-H4 Clear with ✕")
    void clearWithX() {
        SongsPage page = searchKnown();
        page.clear();
        expectRandomAgain(page);
        assertThat(page.isSearchFocused()).isTrue();
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-02-H5 Clear with Esc")
    void clearWithEsc() {
        SongsPage page = searchKnown();
        page.pressEscape();
        expectRandomAgain(page);
        assertThat(page.isSearchFocused()).isTrue();
    }

    private void expectRandomAgain(SongsPage page) {
        eventually(() -> assertThat(page.query()).isEmpty());
        browser.waitForPath("/songs");
        eventually(() -> assertThat(page.random().rowCount()).isEqualTo(20));
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-02-H6 Back and Forward")
    void backAndForward() {
        SongsPage page = searchKnown();
        browser.back();
        browser.waitForPath("/songs");
        eventually(() -> assertThat(page.query()).isEmpty());
        eventually(() -> assertThat(page.random().isPresent()).isTrue());
        browser.forward();
        browser.waitForPath("/songs?q=come+together");
        eventually(() -> assertThat(page.query()).isEqualTo(Catalog.Q_KNOWN));
        eventually(() -> assertThat(page.results().hasRow(SONG, BAND)).isTrue());
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-02-H7 Deep link")
    void deepLink() {
        browser.signInAs(fresh.user(), "/songs?q=daft+punk");
        SongsPage page = new SongsPage(browser);
        eventually(() -> assertThat(page.query()).isEqualTo("daft punk"));
        eventually(() -> assertThat(page.results().rows()).anySatisfy(r -> assertThat(r.artist()).contains("Daft Punk")));
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-02-H8 Load more results")
    void loadMoreResults() {
        browser.signInAs(fresh.user(), "/songs?q=" + data.catalog().qMany());
        SongsPage page = new SongsPage(browser);
        eventually(() -> assertThat(page.results().rowCount()).isEqualTo(20));
        int total = Integer.parseInt(page.status().orElseThrow().replaceAll("^(\\d+).*", "$1"));
        page.loadMoreResults();
        eventually(() -> assertThat(page.results().rowCount()).isEqualTo(Math.min(40, total)));
        eventually(() -> assertThat(page.hasLoadMoreResults()).as("the button stays while more remain").isEqualTo(total > 40));
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-02-H9 Shuffle ends a search")
    void shuffleEndsASearch() {
        SongsPage page = searchKnown();
        page.shuffle();
        expectRandomAgain(page);
    }

    @Test @Happy @P2
    @DisplayName("UT-SONG-02-H10 Add from results")
    void addFromResults() {
        SongsPage page = searchKnown();
        AddMenu menu = page.openAddMenu(SONG, BAND);
        eventually(() -> assertThat(menu.title()).isEqualTo("Add “Come Together” to"));
    }

    @Test @Empty @P2
    @DisplayName("UT-SONG-02-E1 One character")
    void oneCharacter() {
        SongsPage page = songs();
        page.search("a");
        // Longer than the 300 ms pause: nothing may happen.
        stays(Duration.ofMillis(900), () -> {
            assertThat(browser.path()).isEqualTo("/songs");
            assertThat(page.random().rowCount()).isEqualTo(20);
            assertThat(page.status()).isEmpty();
        });
    }

    @Test @Empty @P2
    @DisplayName("UT-SONG-02-E2 Only spaces")
    void onlySpaces() {
        SongsPage page = songs();
        page.search("   ");
        page.pressEnter();
        stays(Duration.ofMillis(900), () -> {
            assertThat(browser.path()).isEqualTo("/songs");
            assertThat(page.random().rowCount()).isEqualTo(20);
            assertThat(page.status()).isEmpty();
        });
    }

    @Test @NotFound @P2
    @DisplayName("UT-SONG-02-N1 No results")
    void noResults() {
        SongsPage page = songs();
        page.search(Catalog.qNone());
        eventually(() -> assertThat(page.states().emptyTitle()).isEqualTo("No songs match “" + Catalog.qNone() + "”"));
        assertThat(page.states().emptyText()).isEqualTo("Check the spelling, or try an artist or album name.");
        page.states().clickAction("Clear search");
        eventually(() -> assertThat(page.random().rowCount()).isEqualTo(20));
    }

    @Test @Invalid @P2
    @DisplayName("UT-SONG-02-I1 Special characters")
    void specialCharacters() {
        String q = "%_'\"<b>x</b>";
        SongsPage page = songs();
        page.search(q);
        page.pressEnter();
        // Either results or the no-results state: both are fine, a crash isn't.
        eventually(() -> assertThat(page.status().orElseGet(() -> page.states().emptyTitle()))
                .as("the query appears as literal text").contains(q));
        assertThat(page.heading()).as("no crash").isEqualTo("Songs");
        assertThat(browser.alertOpen()).isFalse();
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-SONG-02-R1 Search fails")
    void searchFails() {
        SongsPage page = songs();
        browser.network().block("*/api/v1/tracks?q=*");
        page.search(Catalog.Q_KNOWN);
        eventually(Eventually.FAILURE_STATE, () -> assertThat(page.states().errorMessage()).isEqualTo("Search isn't working right now."));
        assertThat(page.states().hasTryAgain()).isTrue();
    }
}
