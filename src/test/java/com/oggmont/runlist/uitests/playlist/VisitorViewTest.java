package com.oggmont.runlist.uitests.playlist;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.data.RunData;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.NotFound;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.RoleCheck;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Pl
@DisplayName("UT-PL-02 Playlist page as a signed-in visitor")
class VisitorViewTest extends UiTest {

    private PlaylistPage asStranger(String path) {
        browser.signInAs(data.stranger(), path);
        PlaylistPage page = new PlaylistPage(browser);
        page.waitSettled();
        return page;
    }

    @Test @Happy @P1
    @DisplayName("UT-PL-02-H1 What a visitor sees")
    void whatAVisitorSees() {
        PlaylistPage page = asStranger(data.plPublic().path());
        eventually(() -> assertThat(page.heading()).isEqualTo("Shown " + run));
        assertThat(page.badge()).isEqualTo("Playlist");
        assertThat(page.hasLink("Ana García")).isTrue();
        assertThat(page.description()).hasValue("Songs for the drive.");
        Matcher meta = Pattern.compile("^3 songs · \\d+ min · (\\d+) favorites$").matcher(page.meta());
        assertThat(meta.matches()).as(page.meta()).isTrue();
        assertThat(Integer.parseInt(meta.group(1))).isGreaterThanOrEqualTo(2);
        assertThat(page.favoriteText()).isEqualTo("Favorite");
        assertThat(page.copyLinkDisabled()).isNull();
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-02-H2 Add a song from someone else's playlist")
    void addASongFromSomeoneElsesPlaylist() {
        TestUser me = fresh.user();
        me.playlist("Mine " + run);
        browser.signInAs(me, data.plPublic().path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.songs("Shown " + run).hasRow("Come Together")).isTrue());
        page.songs("Shown " + run).clickAdd("Come Together", null);
        page.menu().pick("Mine " + run);
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Added “Come Together” to Mine " + run));
        assertThat(data.owner().trackCount(data.plPublic().id())).as("pl_public still has 3 songs").isEqualTo(3);
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-02-H3 Owner link")
    void ownerLink() {
        PlaylistPage page = asStranger(data.plPublic().path());
        page.clickOwner();
        browser.waitForPath("/u/" + data.owner().username());
    }

    @Test @RoleCheck @P2
    @DisplayName("UT-PL-02-F1 No owner controls")
    void noOwnerControls() {
        PlaylistPage page = asStranger(data.plPublic().path());
        eventually(() -> assertThat(page.songs("Shown " + run).rowCount()).isEqualTo(3));
        assertThat(page.hasEditDetails()).isFalse();
        assertThat(page.hasMoreFor("Shown " + run)).isFalse();
        assertThat(page.hasButtonStarting("More for ")).isFalse();
        assertThat(page.hasCapacity()).isFalse();
    }

    @Test @NotFound @P2
    @DisplayName("UT-PL-02-N1 Someone else's private playlist")
    void someoneElsesPrivatePlaylist() {
        PlaylistPage page = asStranger(data.plPrivate().path());
        eventually(() -> assertThat(page.isNotFound()).isTrue());
        assertThat(page.hasLink("Go to Home")).isTrue();
    }

    @Test @NotFound @P2
    @DisplayName("UT-PL-02-N2 Doesn't exist")
    void doesntExist() {
        PlaylistPage page = asStranger("/playlists/" + RunData.MISSING_ID);
        eventually(() -> assertThat(page.isNotFound()).isTrue());
    }

    @Test @NotFound @P2
    @DisplayName("UT-PL-02-N3 Deleted")
    void deleted() {
        TestUser me = fresh.user();
        Playlist gone = me.playlist("Gone " + run);
        me.deletePlaylist(gone.id());
        PlaylistPage page = asStranger(gone.path());
        eventually(() -> assertThat(page.isNotFound()).isTrue());
    }

    @Test @NotFound @P2
    @DisplayName("UT-PL-02-N4 Not a number")
    void notANumber() {
        PlaylistPage page = asStranger("/playlists/abc");
        // Today's behavior (Q-UT-02): the API answers 400, shown as a load error.
        eventually(Eventually.FAILURE_STATE, () -> assertThat(page.states().errorMessage()).isEqualTo("Couldn't load this playlist."));
        assertThat(page.states().hasTryAgain()).isTrue();
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-PL-02-R1 Songs fail")
    void songsFail() {
        PlaylistPage page = asStranger(data.plPublic().path());
        browser.network().block("*/api/v1/playlists/*/tracks*");
        browser.reload();
        eventually(() -> assertThat(page.heading()).isEqualTo("Shown " + run));
        eventually(Eventually.FAILURE_STATE, () -> assertThat(page.states().errorMessage()).isEqualTo("Couldn't load the songs."));
        assertThat(page.states().hasTryAgain()).isTrue();
    }
}
