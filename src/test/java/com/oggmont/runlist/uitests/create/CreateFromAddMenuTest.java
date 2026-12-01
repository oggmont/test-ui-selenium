package com.oggmont.runlist.uitests.create;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.pages.components.AddMenu;
import com.oggmont.runlist.uitests.pages.components.PlaylistFormDialog;
import com.oggmont.runlist.uitests.pages.components.Toast;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Limit;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Cre
@DisplayName("UT-CRE-02 Create a playlist from the add menu")
class CreateFromAddMenuTest extends UiTest {

    private SongsPage onSearch(TestUser me) {
        browser.signInAs(me, "/songs?q=come+together");
        return new SongsPage(browser);
    }

    @Test @Happy @P1
    @DisplayName("UT-CRE-02-H1 Create with the song in it")
    void createWithTheSongInIt() {
        TestUser me = fresh.user();
        SongsPage songs = onSearch(me);
        songs.openAddMenu("Come Together", "The Beatles").clickNewPlaylist();
        PlaylistFormDialog dialog = PlaylistFormDialog.create(browser);
        dialog.waitOpen();
        eventually(() -> assertThat(dialog.firstSongNote()).isEqualTo("“Come Together” will be the first song."));
        dialog.typeName("Road " + run).submit();
        eventually(() -> assertThat(new Toast(browser).message()).isEqualTo("Created Road " + run + " and added “Come Together”"));
        assertThat(browser.path()).isEqualTo("/songs?q=come+together");
        Playlist road = me.ownedPlaylists().stream().filter(p -> p.name().equals("Road " + run)).findFirst().orElseThrow();
        assertThat(me.trackNames(road.id())).containsExactly("Come Together");
    }

    @Test @Happy @P2
    @DisplayName("UT-CRE-02-H2 Cancel creates nothing")
    void cancelCreatesNothing() {
        SongsPage songs = onSearch(fresh.user());
        songs.openAddMenu("Come Together", "The Beatles").clickNewPlaylist();
        PlaylistFormDialog dialog = PlaylistFormDialog.create(browser);
        dialog.waitOpen();
        dialog.cancel();
        eventually(() -> assertThat(dialog.isOpen()).isFalse());
        AddMenu menu = songs.openAddMenu("Come Together", "The Beatles");
        eventually(() -> assertThat(menu.message()).isEqualTo("You don't have a playlist yet."));
    }

    @Test @Limit @P3
    @DisplayName("UT-CRE-02-L1 At 20 playlists")
    void at20Playlists() {
        TestUser me = fresh.user();
        me.playlistsUpTo(20, "Bulk");
        SongsPage songs = onSearch(me);
        songs.openAddMenu("Come Together", "The Beatles").clickNewPlaylist();
        eventually(() -> assertThat(new Toast(browser).message())
                .isEqualTo("You have 20 playlists, the most allowed. Delete one to make a new one."));
        assertThat(PlaylistFormDialog.create(browser).isOpen()).as("no dialog").isFalse();
    }
}
