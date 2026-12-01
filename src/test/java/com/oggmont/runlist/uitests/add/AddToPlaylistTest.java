package com.oggmont.runlist.uitests.add;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.pages.components.AddMenu;
import com.oggmont.runlist.uitests.pages.components.Toast;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.Limit;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.Stale;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Keys;

@Area.Add
@DisplayName("UT-ADD-01 Add a song to a playlist")
class AddToPlaylistTest extends UiTest {

    private static final String SONG = "Come Together";
    private static final String BAND = "The Beatles";
    private static final List<String> EIGHT = List.of("Alpha", "Beta", "Gamma", "Delta", "Epsilon", "Zeta", "Eta", "Theta");

    private TestUser me;
    private final Map<String, Playlist> pl = new LinkedHashMap<>();
    private SongsPage songs;

    /** A fresh user with these playlists ({@code <name> {run}}, empty), signed in on the search. */
    private void startOnSearch(List<String> names) {
        me = fresh.user();
        names.forEach(n -> pl.put(n, me.playlist(n + " " + run)));
        openSearch();
    }

    private void openSearch() {
        browser.signInAs(me, "/songs?q=come+together");
        songs = new SongsPage(browser);
        eventually(() -> assertThat(songs.results().hasRow(SONG, BAND)).isTrue());
    }

    private AddMenu openMenu() {
        return songs.openAddMenu(SONG, BAND);
    }

    private Toast toast() {
        return new Toast(browser);
    }

    @Test @Happy @P1
    @DisplayName("UT-ADD-01-H1 Add to a playlist")
    void addToAPlaylist() {
        startOnSearch(List.of("Alpha", "Beta"));
        AddMenu menu = openMenu();
        menu.pick("Beta " + run);
        eventually(() -> assertThat(menu.isOpen()).as("the menu closes").isFalse());
        eventually(() -> assertThat(toast().message()).isEqualTo("Added “Come Together” to Beta " + run));
        assertThat(toast().hasUndo()).isTrue();
        PlaylistPage page = new PlaylistPage(browser).open(pl.get("Beta").id());
        eventually(() -> assertThat(page.songs("Beta " + run).hasRow(SONG)).isTrue());
    }

    @Test @Happy @P2
    @DisplayName("UT-ADD-01-H2 What the menu shows")
    void whatTheMenuShows() {
        startOnSearch(List.of("Alpha", "Beta"));
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.names()).containsExactly("Alpha " + run, "Beta " + run));
        assertThat(menu.title()).isEqualTo("Add “Come Together” to");
        assertThat(menu.hasGroup("All playlists (A–Z)")).isTrue();
        assertThat(menu.item("Alpha " + run).status()).isEqualTo("0/20");
        assertThat(menu.item("Beta " + run).status()).isEqualTo("0/20");
        assertThat(menu.hasNewPlaylist()).isTrue();
        assertThat(menu.hasGroup("Last used")).as("nothing added yet").isFalse();
    }

    @Test @Happy @P2
    @DisplayName("UT-ADD-01-H3 Already added")
    void alreadyAdded() {
        startOnSearch(List.of("Alpha", "Beta"));
        openMenu().pick("Beta " + run);
        eventually(() -> assertThat(toast().message()).startsWith("Added"));
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.item("Beta " + run).status()).isEqualTo("✓ Added"));
        assertThat(menu.item("Beta " + run).disabled()).isTrue();
    }

    @Test @Happy @P2
    @DisplayName("UT-ADD-01-H4 Last used first")
    void lastUsedFirst() {
        me = fresh.user();
        me.playlist("Alpha " + run);
        Playlist beta = me.playlist("Beta " + run);
        me.addTracks(beta.id(), List.of(data.catalog().t2().id()));
        openSearch();
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.hasGroup("Last used")).isTrue());
        assertThat(menu.entriesFor("Beta " + run)).as("under Last used and in the A–Z group").isEqualTo(2);
        assertThat(menu.names().get(0)).isEqualTo("Beta " + run);
    }

    @Test @Happy @P2
    @DisplayName("UT-ADD-01-H5 A–Z ignores case and accents")
    void aToZIgnoresCaseAndAccents() {
        startOnSearch(List.of("zeta", "Álbum", "beta"));
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.names()).containsExactly("Álbum " + run, "beta " + run, "zeta " + run));
    }

    @Test @Happy @P2
    @DisplayName("UT-ADD-01-H6 Undo")
    void undo() {
        startOnSearch(List.of("Alpha", "Beta"));
        openMenu().pick("Beta " + run);
        eventually(() -> assertThat(toast().message()).startsWith("Added"));
        toast().clickUndo();
        eventually(() -> assertThat(toast().message()).isEqualTo("Removed “Come Together” from Beta " + run));
        eventually(() -> assertThat(me.trackCount(pl.get("Beta").id())).isZero());
    }

    @Test @Happy @P2
    @DisplayName("UT-ADD-01-H7 Filter with 8 or more playlists")
    void filterWith8OrMorePlaylists() {
        startOnSearch(EIGHT);
        me.addTracks(pl.get("Gamma").id(), List.of(data.catalog().t2().id())); // a Last used group to hide
        browser.reload();
        eventually(() -> assertThat(songs.results().hasRow(SONG, BAND)).isTrue());
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.isFilterFocused()).as("Filter playlists has focus on open").isTrue());
        eventually(() -> assertThat(menu.hasGroup("Last used")).isTrue());
        menu.filter("beta");
        eventually(() -> assertThat(menu.names()).containsExactly("Beta " + run));
        assertThat(menu.hasGroup("Last used")).as("hidden while filtering").isFalse();
    }

    @Test @Happy @P3
    @DisplayName("UT-ADD-01-H8 Keyboard")
    void keyboard() {
        startOnSearch(List.of("Alpha", "Beta"));
        songs.results().focusAdd(SONG, BAND);
        songs.pressKey(Keys.ENTER);
        AddMenu menu = songs.menu();
        menu.waitOpen();
        eventually(() -> assertThat(menu.items()).hasSize(2));
        songs.pressKey(Keys.ARROW_DOWN);
        songs.pressKey(Keys.ENTER);
        eventually(() -> assertThat(toast().message()).matches("^Added “Come Together” to (Alpha|Beta) " + run + "$"));
        songs.results().focusAdd(SONG, BAND);
        songs.pressKey(Keys.ENTER);
        menu.waitOpen();
        menu.pressEscape();
        eventually(() -> assertThat(menu.isOpen()).isFalse());
        eventually(() -> assertThat(songs.results().isAddFocused(SONG, BAND)).as("focus returns to the Add button").isTrue());
    }

    @Test @Happy @P2
    @DisplayName("UT-ADD-01-H9 From Home")
    void fromHome() {
        me = fresh.user();
        me.playlist("Alpha " + run);
        browser.signInAs(me, "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.songs().rowCount()).isEqualTo(6));
        String title = home.songs().clickAddAt(0);
        AddMenu menu = new AddMenu(browser);
        menu.pick("Alpha " + run);
        eventually(() -> assertThat(toast().message()).isEqualTo("Added “" + title + "” to Alpha " + run));
    }

    @Test @Empty @P2
    @DisplayName("UT-ADD-01-E1 No playlists yet")
    void noPlaylistsYet() {
        startOnSearch(List.of());
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.message()).isEqualTo("You don't have a playlist yet."));
        assertThat(menu.hasNewPlaylist()).isTrue();
    }

    @Test @Empty @P2
    @DisplayName("UT-ADD-01-E2 Filter matches nothing")
    void filterMatchesNothing() {
        startOnSearch(EIGHT);
        AddMenu menu = openMenu();
        menu.filter("zzz");
        eventually(() -> assertThat(menu.message()).isEqualTo("No playlists match “zzz”."));
    }

    @Test @Limit @P3
    @DisplayName("UT-ADD-01-L1 Full playlist")
    void fullPlaylist() {
        me = fresh.user();
        Playlist alpha = me.playlist("Alpha " + run);
        me.fill(alpha.id(), 20, data.catalog().tMany());
        openSearch();
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.item("Alpha " + run).status()).isEqualTo("Full"));
        assertThat(menu.item("Alpha " + run).disabled()).isTrue();
    }

    @Test @Limit @P3
    @DisplayName("UT-ADD-01-L2 Full behind the menu")
    void fullBehindTheMenu() {
        me = fresh.user();
        Playlist alpha = me.playlist("Alpha " + run);
        me.fill(alpha.id(), 19, data.catalog().tMany());
        openSearch();
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.item("Alpha " + run).status()).isEqualTo("19/20"));
        me.addTracks(alpha.id(), List.of(data.catalog().tMany().get(19)));
        menu.pick("Alpha " + run);
        eventually(() -> assertThat(toast().message())
                .isEqualTo("Alpha " + run + " is full (20 songs). Remove a song or pick another playlist."));
        assertThat(me.trackCount(alpha.id())).isEqualTo(20);
    }

    @Test @Stale @P3
    @DisplayName("UT-ADD-01-P1 Playlist changed meanwhile")
    void playlistChangedMeanwhile() {
        me = fresh.user();
        Playlist alpha = me.playlist("Alpha " + run, data.catalog().t2());
        openSearch();
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.item("Alpha " + run).status()).isEqualTo("1/20"));
        me.addTracks(alpha.id(), List.of(data.catalog().t5().id())); // touch(Alpha)
        menu.pick("Alpha " + run);
        eventually(() -> assertThat(toast().message()).isEqualTo("Added “Come Together” to Alpha " + run));
        int count = Eventually.eventually(() -> me.trackCount(alpha.id()), n -> n == 3, Duration.ofSeconds(10));
        assertThat(count).as("its song, the touch and Come Together").isEqualTo(3);
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-ADD-01-R1 Menu list fails")
    void menuListFails() {
        startOnSearch(List.of("Alpha", "Beta"));
        browser.network().block("*/api/v1/me/playlists*");
        AddMenu menu = openMenu();
        eventually(Eventually.FAILURE_STATE, () -> assertThat(menu.message()).contains("Couldn't load your playlists."));
        assertThat(menu.hasTryAgain()).isTrue();
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-ADD-01-R2 Add fails")
    void addFails() {
        startOnSearch(List.of("Alpha", "Beta"));
        AddMenu menu = openMenu();
        eventually(() -> assertThat(menu.items()).hasSize(2));
        browser.network().block("*/api/v1/playlists/*/tracks*");
        menu.pick("Alpha " + run);
        eventually(() -> assertThat(toast().message())
                .isEqualTo("Couldn't add “Come Together” to Alpha " + run + ". Can't reach the server. Check your connection."));
        browser.network().unblock();
        AddMenu again = openMenu();
        eventually(() -> assertThat(again.item("Alpha " + run).status()).isEqualTo("0/20"));
    }
}
