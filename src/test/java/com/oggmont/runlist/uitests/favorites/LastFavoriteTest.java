package com.oggmont.runlist.uitests.favorites;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.components.ConfirmDialog;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Fav
@DisplayName("UT-FAV-05 Last favorite")
class LastFavoriteTest extends UiTest {

    private Playlist solo;
    private PlaylistPage page;

    private String name() {
        return "Solo " + run;
    }

    /** fresh is the only one with Solo (owned by fresh2, Diego Ramos, who favorited it, then left it). */
    private TestUser onlyOneWithSolo() {
        TestUser me = fresh.user();
        TestUser owner = fresh.user("Diego Ramos");
        solo = owner.playlist(name());
        owner.favorite(solo);
        me.favorite(solo);
        owner.unfavorite(solo);
        return me;
    }

    private ConfirmDialog asksFirst() {
        browser.signInAs(onlyOneWithSolo(), solo.path());
        page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorited"));
        page.clickFavorite();
        ConfirmDialog dialog = new ConfirmDialog(browser, "Remove " + name() + " from favorites?");
        eventually(() -> assertThat(dialog.isOpen()).isTrue());
        return dialog;
    }

    @Test @Happy @P1
    @DisplayName("UT-FAV-05-H1 Asks first")
    void asksFirstCase() {
        ConfirmDialog dialog = asksFirst();
        assertThat(dialog.text()).contains(
                "You're the only one who has it, so it becomes private and only Diego Ramos will be able to open it.");
        assertThat(dialog.hasButton("Cancel")).isTrue();
        assertThat(dialog.hasButton("Remove")).isTrue();
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-05-H2 Remove")
    void remove() {
        asksFirst().click("Remove");
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Removed " + name() + " from favorites. It's now private."));
        assertThat(page.toast().hasUndo()).as("no Undo").isFalse();
        browser.waitForPath("/");
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-05-H3 Can't open it again")
    void cantOpenItAgain() {
        asksFirst().click("Remove");
        browser.waitForPath("/");
        page.open(solo.id());
        eventually(() -> assertThat(page.isNotFound()).isTrue());
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-05-H4 Cancel")
    void cancel() {
        ConfirmDialog dialog = asksFirst();
        dialog.click("Cancel");
        eventually(() -> assertThat(dialog.isOpen()).isFalse());
        assertThat(page.favoriteText()).isEqualTo("Favorited");
        Eventually.stays(Duration.ofMillis(1500), () -> assertThat(page.toast().isShown()).as("no toast").isFalse());
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-05-H5 From the Home shelf")
    void fromTheHomeShelf() {
        browser.signInAs(onlyOneWithSolo(), "/");
        HomePage home = new HomePage(browser);
        home.clickHeart("Remove " + name() + " from favorites");
        eventually(() -> assertThat(new ConfirmDialog(browser, "Remove " + name() + " from favorites?").isOpen()).isTrue());
    }
}
