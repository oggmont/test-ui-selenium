package com.oggmont.runlist.uitests.playlist;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Limit;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.Seed;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Pl
@DisplayName("UT-PL-01 Playlist page as its owner")
class OwnerViewTest extends UiTest {

    static final List<String> T123 = List.of("Come Together", "Something", "Maxwell's Silver Hammer");

    private PlaylistPage asOwner(Playlist p) {
        browser.signInAs(data.owner(), p.path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo(p.name()));
        return page;
    }

    @Test @Happy @P1
    @DisplayName("UT-PL-01-H1 Private playlist")
    void privatePlaylist() {
        PlaylistPage page = asOwner(data.plPrivate());
        assertThat(page.badge()).isEqualTo("Private playlist · only you");
        assertThat(page.ownerHref("Ana García")).isEqualTo("/u/" + data.owner().username());
        assertThat(page.description()).hasValue("Not for sharing.");
        eventually(() -> assertThat(page.meta()).matches("^3 songs · \\d+ min · 0 favorites$"));
        assertThat(page.favoriteText()).isEqualTo("Favorite");
        assertThat(page.favoritePressed()).isEqualTo("false");
        assertThat(page.copyLinkDisabled()).isEqualTo("true");
        assertThat(page.hasEditDetails()).isTrue();
        assertThat(page.hasMoreFor("Hidden " + run)).isTrue();
        assertThat(page.hasPrivateHint()).isTrue();
        eventually(() -> assertThat(T123).allSatisfy(song -> assertThat(page.hasMoreFor(song)).as("More for " + song).isTrue()));
        assertThat(page.capacity()).contains("3 / 20 songs");
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-01-H2 Public, on my profile")
    void publicOnMyProfile() {
        PlaylistPage page = asOwner(data.plPublic());
        eventually(() -> assertThat(page.badge()).isEqualTo("Public playlist · on your profile"));
        assertThat(page.favoriteText()).isEqualTo("Favorited");
        assertThat(page.favoritePressed()).isEqualTo("true");
        assertThat(page.copyLinkDisabled()).isNull();
        assertThat(page.hasPrivateHint()).isFalse();
        Matcher m = Pattern.compile("· (\\d+) favorites?$").matcher(page.meta());
        assertThat(m.find()).isTrue();
        assertThat(Integer.parseInt(m.group(1))).as("other cases favorite it too").isGreaterThanOrEqualTo(2);
    }

    @Test @Happy @P2
    @DisplayName("UT-PL-01-H3 Public through someone else")
    void publicThroughSomeoneElse() {
        PlaylistPage page = asOwner(data.plFanned());
        eventually(() -> assertThat(page.badge()).isEqualTo("Public playlist · in 1 person's favorites"));
        assertThat(page.favoritePressed()).isEqualTo("false");
    }

    @Test @Empty @P2
    @DisplayName("UT-PL-01-E1 No songs")
    void noSongs() {
        PlaylistPage page = asOwner(data.plEmpty());
        eventually(() -> assertThat(page.states().emptyTitle()).isEqualTo("No songs yet"));
        assertThat(page.states().emptyText()).isEqualTo("Add songs from Home or the Songs screen.");
        assertThat(page.hasCapacity()).as("no n / 20 footer").isFalse();
        page.clickFindSongs();
        browser.waitForPath("/songs");
    }

    @Test @Limit @P3
    @DisplayName("UT-PL-01-L1 Full")
    void full() {
        TestUser me = fresh.user();
        Playlist p = me.playlist("Full " + run);
        me.fill(p.id(), 20, data.catalog().tMany());
        browser.signInAs(me, p.path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.capacity()).contains("20 / 20 songs"));
        assertThat(page.full()).isEqualTo("Full");
    }

    @Test @Limit @Seed @P3
    @DisplayName("UT-PL-01-L2 Seed playlist over the limit")
    void seedPlaylistOverTheLimit() {
        browser.signInAs(data.admin().orElseThrow(), "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.mine().count()).isPositive());
        home.mine().openFirst();
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.hasCapacity()).isTrue());
        Matcher m = Pattern.compile("(\\d+) / 20 songs").matcher(page.capacity());
        assertThat(m.find()).isTrue();
        int n = Integer.parseInt(m.group(1));
        assertThat(n).isGreaterThan(20);
        assertThat(page.hasFull()).isTrue();
        if (n > 100) {
            assertThat(page.more()).isEqualTo("… and " + (n - 100) + " more songs");
        }
    }
}
