package com.oggmont.runlist.uitests.responsive;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.Page;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.ProfilePage;
import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.pages.components.AddMenu;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.pages.components.PlaylistFormDialog;
import com.oggmont.runlist.uitests.pages.components.SongTable;
import com.oggmont.runlist.uitests.pages.components.TabBar;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.browser.Viewport;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.Phone;
import com.oggmont.runlist.uitests.support.tags.RoleCheck;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.Rectangle;

@Area.Resp
@DisplayName("UT-RESP-01 Phone")
class PhoneTest extends UiTest {

    @Test @Happy @P1 @Phone
    @DisplayName("UT-RESP-01-H1 Tab bar")
    void tabBar() {
        browser.signInAs(fresh.user(), "/");
        TabBar tabs = new TabBar(browser);
        eventually(() -> assertThat(tabs.isShown()).isTrue());
        assertThat(List.of("Home", "Songs", "Discover", "Me")).allSatisfy(t -> assertThat(tabs.isTabShown(t)).as(t).isTrue());
        Header header = new Header(browser);
        assertThat(header.isNavShown()).as("the Main nav isn't displayed").isFalse();
        assertThat(header.isAccountMenuShown()).as("the account menu isn't displayed").isFalse();
        assertThat(header.isNewPlaylistShown()).as("New playlist is displayed (a +)").isTrue();
    }

    @Test @Happy @P2 @Phone
    @DisplayName("UT-RESP-01-H2 Tabs navigate")
    void tabsNavigate() {
        TestUser me = fresh.user();
        browser.signInAs(me, "/");
        TabBar tabs = new TabBar(browser);
        for (List<String> step : List.of(List.of("Songs", "/songs"), List.of("Discover", "/discover"), List.of("Me", "/u/" + me.username()))) {
            tabs.clickTab(step.get(0));
            browser.waitForPath(step.get(1));
            eventually(() -> assertThat(tabs.tabCurrent(step.get(0))).isEqualTo("page"));
        }
    }

    @Test @Happy @P2 @Phone
    @DisplayName("UT-RESP-01-H3 Two-line song rows")
    void twoLineSongRows() {
        browser.signInAs(fresh.user(), "/songs");
        SongTable random = new SongsPage(browser).random();
        eventually(() -> assertThat(random.rowCount()).isEqualTo(20));
        assertThat(random.rows()).allSatisfy(r -> {
            assertThat(r.titleShown()).isTrue();
            assertThat(r.subShown()).as("the second line").isTrue();
            assertThat(r.sub()).isEqualTo(String.join(" · ", List.of(r.artist(), r.album()).stream().filter(s -> !s.isBlank()).toList()));
            assertThat(r.artistShown()).as("the Artist column is hidden").isFalse();
        });
        assertThat(random.hasColumnHeaderShown("Artist")).isFalse();
        assertThat(random.hasColumnHeaderShown("Album")).isFalse();
    }

    @Test @Happy @P2 @Phone
    @DisplayName("UT-RESP-01-H4 Add menu as a bottom sheet")
    void addMenuAsABottomSheet() {
        browser.signInAs(fresh.user(), "/songs");
        SongsPage songs = new SongsPage(browser);
        eventually(() -> assertThat(songs.random().rowCount()).isEqualTo(20));
        songs.random().clickAddAt(0);
        AddMenu menu = songs.menu();
        menu.waitOpen();
        // The sheet slides in: wait until it rests at the bottom.
        eventually(() -> {
            Rectangle box = menu.box();
            assertThat(Math.abs(box.getY() + box.getHeight() - Viewport.PHONE.height())).as("bottom edge at the viewport's bottom").isLessThanOrEqualTo(1);
            assertThat(box.getWidth()).as("spans the width").isEqualTo(Viewport.PHONE.width());
        });
        browser.script("""
                const el = document.elementFromPoint(20, 20);
                ['pointerdown', 'mousedown', 'pointerup', 'mouseup', 'click'].forEach((type) =>
                  el.dispatchEvent(new PointerEvent(type, { bubbles: true, clientX: 20, clientY: 20, pointerType: 'touch' })));""");
        eventually(() -> assertThat(menu.isOpen()).as("a tap above closes it").isFalse());
    }

    @Test @Happy @P2 @Phone
    @DisplayName("UT-RESP-01-H5 Full-screen dialog")
    void fullScreenDialog() {
        browser.signInAs(fresh.user(), "/");
        new Header(browser).clickNewPlaylist();
        PlaylistFormDialog dialog = PlaylistFormDialog.create(browser);
        dialog.waitOpen();
        eventually(() -> {
            Rectangle box = dialog.box();
            assertThat(box.getWidth()).isEqualTo(Viewport.PHONE.width());
            assertThat(box.getHeight()).isEqualTo(Viewport.PHONE.height());
        });
    }

    @Test @Happy @P2 @Phone
    @DisplayName("UT-RESP-01-H6 Log out on my profile")
    void logOutOnMyProfile() {
        browser.signInAs(fresh.user(), "/");
        new TabBar(browser).clickTab("Me");
        eventually(() -> assertThat(new ProfilePage(browser).isLogOutShown()).isTrue());
    }

    @ParameterizedTest(name = "UT-RESP-01-H7 No sideways scroll [{0}]")
    @ValueSource(strings = {"/", "/songs", "/discover", "/u/{me}", "/playlists/{pl_public}"})
    @Happy @P2 @Phone
    @DisplayName("UT-RESP-01-H7 No sideways scroll")
    void noSidewaysScroll(String route) {
        TestUser me = fresh.user();
        String path = route.replace("{me}", me.username()).replace("/playlists/{pl_public}", data.plPublic().path());
        browser.signInAs(me, path);
        Page page = new HomePage(browser);
        page.waitForHeading();
        eventually(() -> assertThat(page.isLoading()).isFalse());
        assertThat(page.horizontalOverflow()).as("scrollWidth ≤ innerWidth").isLessThanOrEqualTo(0);
    }

    @Test @RoleCheck @P2 @Phone
    @DisplayName("UT-RESP-01-F1 No tab bar signed out")
    void noTabBarSignedOut() {
        PlaylistPage page = new PlaylistPage(browser).open(data.plPublic().id());
        eventually(() -> assertThat(page.heading()).isEqualTo("Shown " + run));
        assertThat(new TabBar(browser).isPresent()).isFalse();
    }

    @Test @RoleCheck @P2
    @DisplayName("UT-RESP-01-F2 Log out only on phones")
    void logOutOnlyOnPhones() {
        TestUser me = fresh.user();
        browser.signInAs(me, "/u/" + me.username());
        ProfilePage profile = new ProfilePage(browser);
        profile.waitForHeading();
        assertThat(profile.isLogOutShown()).as("in the account menu at desktop size").isFalse();
    }
}
