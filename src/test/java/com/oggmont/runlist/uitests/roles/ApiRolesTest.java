package com.oggmont.runlist.uitests.roles;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.pages.components.AddMenu;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Collab;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.NotFound;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.Seed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The UI v1 has no collaborator or admin screens; these cases pin down what it shows today. */
@Area.Role
@DisplayName("UT-ROLE-01 Collaborators and account roles")
class ApiRolesTest extends UiTest {

    private void opensPrivateSharedPlaylist(TestUser collaborator) {
        browser.signInAs(collaborator, data.plShared().path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo("Shared " + run));
        assertThat(page.badge()).isEqualTo("Playlist");
        eventually(() -> assertThat(page.hasButton("Add Come Together to a playlist")).as("rows have Add").isTrue());
        assertThat(page.hasButtonStarting("More for ")).isFalse();
        assertThat(page.hasEditDetails()).isFalse();
        assertThat(page.copyLinkDisabled()).isEqualTo("true");
    }

    @Test @Happy @Collab @P3
    @DisplayName("UT-ROLE-01-H1 Editor opens a private shared playlist")
    void editorOpensAPrivateSharedPlaylist() {
        opensPrivateSharedPlaylist(data.editor());
    }

    @Test @Happy @Collab @P3
    @DisplayName("UT-ROLE-01-H2 Viewer opens it too")
    void viewerOpensItToo() {
        opensPrivateSharedPlaylist(data.viewer());
    }

    @Test @Happy @Collab @P3
    @DisplayName("UT-ROLE-01-H3 Not in the editor's add menu")
    void notInTheEditorsAddMenu() {
        browser.signInAs(data.editor(), "/songs?q=come+together");
        AddMenu menu = new SongsPage(browser).openAddMenu("Come Together", "The Beatles");
        eventually(() -> assertThat(menu.message()).isEqualTo("You don't have a playlist yet."));
        assertThat(menu.names()).doesNotContain("Shared " + run);
    }

    @Test @Happy @Seed @P3
    @DisplayName("UT-ROLE-01-H4 Admin sees a normal app")
    void adminSeesANormalApp() {
        browser.signInAs(data.admin().orElseThrow(), "/");
        new HomePage(browser).waitForHeading();
        Header header = new Header(browser);
        eventually(() -> assertThat(header.hasAccountMenu()).isTrue());
        assertThat(header.navLinkCount()).isEqualTo(3);
        assertThat(List.of("Home", "Songs", "Discover")).allSatisfy(n -> assertThat(header.hasNavLink(n)).isTrue());
        assertThat(header.hasNewPlaylist()).isTrue();
        assertThat(header.linkCount()).as("the logo and the three nav links: no admin links").isEqualTo(4);
    }

    @Test @NotFound @Seed @P3
    @DisplayName("UT-ROLE-01-N1 Admin can't open someone else's private playlist")
    void adminCantOpenSomeoneElsesPrivatePlaylist() {
        browser.signInAs(data.admin().orElseThrow(), data.plPrivate().path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.isNotFound()).isTrue());
    }
}
