package com.oggmont.runlist.uitests.playlist;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.components.SongTable;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.api.Track;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.Stale;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Pl
@DisplayName("UT-PL-05 Remove a song")
class RemoveSongTest extends UiTest {

    private TestUser me;
    private Playlist list;
    private PlaylistPage page;

    /** fresh with {@code List {run}} holding these songs, open on its page. */
    private SongTable withList(List<Track> tracks) {
        me = fresh.user();
        list = me.playlist("List " + run, tracks, null);
        browser.signInAs(me, list.path());
        page = new PlaylistPage(browser);
        SongTable songs = page.songs("List " + run);
        eventually(() -> assertThat(songs.rowCount()).isEqualTo(tracks.size()));
        return songs;
    }

    private SongTable withList() {
        return withList(data.catalog().t123());
    }

    @Test @Happy @P1
    @DisplayName("UT-PL-05-H1 Remove")
    void remove() {
        SongTable songs = withList();
        songs.remove("Something");
        eventually(() -> assertThat(songs.hasRow("Something")).isFalse());
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Removed “Something”"));
        assertThat(page.toast().hasUndo()).isTrue();
        eventually(() -> assertThat(page.capacity()).contains("2 / 20 songs"));
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-05-H2 Undo")
    void undo() {
        SongTable songs = withList();
        songs.remove("Something");
        eventually(() -> assertThat(songs.rowCount()).isEqualTo(2));
        page.toast().clickUndo();
        eventually(() -> assertThat(songs.titles()).hasSize(3).element(1).isEqualTo("Something"));
        eventually(() -> assertThat(page.capacity()).contains("3 / 20 songs"));
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-05-H3 Remove the last song")
    void removeTheLastSong() {
        SongTable songs = withList(List.of(data.catalog().t1()));
        songs.remove("Come Together");
        eventually(() -> assertThat(page.states().emptyTitle()).isEqualTo("No songs yet"));
        assertThat(page.hasLink("Find songs")).isTrue();
    }

    @Test @Stale @P3
    @DisplayName("UT-PL-05-P1 Changed meanwhile")
    void changedMeanwhile() {
        SongTable songs = withList();
        me.addTracks(list.id(), List.of(data.catalog().t5().id())); // touch(P)
        songs.remove("Something");
        eventually(() -> assertThat(page.toast().message()).isEqualTo("This playlist changed. We've reloaded it."));
        eventually(() -> assertThat(songs.rowCount()).as("the current songs").isEqualTo(4));
        assertThat(songs.hasRow("Something")).isTrue();
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-PL-05-R1 Fails")
    void fails() {
        SongTable songs = withList();
        browser.network().block("*/api/v1/playlists/*/tracks/*");
        songs.remove("Something");
        eventually(() -> assertThat(page.toast().message()).startsWith("Couldn't remove the song."));
        eventually(() -> assertThat(songs.hasRow("Something")).as("Something is back").isTrue());
    }
}
