package com.oggmont.runlist.uitests.create;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.components.ConfirmDialog;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.pages.components.PlaylistFormDialog;
import com.oggmont.runlist.uitests.pages.components.Toast;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.Invalid;
import com.oggmont.runlist.uitests.support.tags.Limit;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import java.time.Duration;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Cre
@DisplayName("UT-CRE-01 Create a playlist from the header")
class CreateFromHeaderTest extends UiTest {

    private static final String AT_LIMIT = "You have 20 playlists, the most allowed. Delete one to make a new one.";

    private PlaylistFormDialog openCreate(TestUser me) {
        browser.signInAs(me, "/");
        new HomePage(browser).waitForHeading();
        new Header(browser).clickNewPlaylist();
        PlaylistFormDialog dialog = PlaylistFormDialog.create(browser);
        dialog.waitOpen();
        return dialog;
    }

    private PlaylistFormDialog openCreate() {
        return openCreate(fresh.user());
    }

    @Test @Happy @P1
    @DisplayName("UT-CRE-01-H1 Create with name and description")
    void createWithNameAndDescription() {
        PlaylistFormDialog dialog = openCreate();
        dialog.typeName("Sunday " + run).typeDescription("Coffee and vinyl.").submit();
        eventually(() -> assertThat(new Toast(browser).message()).isEqualTo("Created Sunday " + run));
        browser.waitForPath(Pattern.compile("/playlists/\\d+"));
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo("Sunday " + run));
        assertThat(page.description()).hasValue("Coffee and vinyl.");
        assertThat(page.badge()).isEqualTo("Private playlist · only you");
        eventually(() -> assertThat(page.states().emptyTitle()).isEqualTo("No songs yet"));
    }

    @Test @Happy @P2
    @DisplayName("UT-CRE-01-H2 Name only")
    void nameOnly() {
        openCreate().typeName("Bare " + run).submit();
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo("Bare " + run));
        assertThat(page.description()).isEmpty();
    }

    @Test @Happy @P2
    @DisplayName("UT-CRE-01-H3 The dialog on open")
    void theDialogOnOpen() {
        PlaylistFormDialog dialog = openCreate();
        eventually(() -> assertThat(dialog.isNameFocused()).isTrue());
        assertThat(dialog.isSubmitDisabled()).isTrue();
        eventually(() -> assertThat(dialog.note())
                .isEqualTo("Private: only you can see it. Favorite it to make it public. You have 0 of 20 playlists."));
    }

    @Test @Happy @P2
    @DisplayName("UT-CRE-01-H4 Counters")
    void counters() {
        PlaylistFormDialog dialog = openCreate();
        dialog.typeName("Sunday Morning");
        eventually(() -> assertThat(dialog.nameCounter()).isEqualTo("14/120"));
        assertThat(dialog.descriptionCounter()).isEqualTo("0/2000");
    }

    @Test @Happy @P2
    @DisplayName("UT-CRE-01-H5 Cancel an empty form")
    void cancelAnEmptyForm() {
        PlaylistFormDialog dialog = openCreate();
        dialog.cancel();
        eventually(() -> assertThat(dialog.isOpen()).isFalse());
        assertThat(ConfirmDialog.anyOpen(browser)).as("no confirmation").isFalse();
    }

    @Test @Happy @P2
    @DisplayName("UT-CRE-01-H6 Keep editing")
    void keepEditing() {
        PlaylistFormDialog dialog = openCreate();
        dialog.typeName("Keep " + run);
        dialog.pressEscape();
        ConfirmDialog discard = new ConfirmDialog(browser, "Discard this playlist?");
        eventually(() -> assertThat(discard.text()).contains("What you typed will be lost."));
        discard.click("Keep editing");
        eventually(() -> assertThat(dialog.name()).isEqualTo("Keep " + run));
    }

    @Test @Happy @P2
    @DisplayName("UT-CRE-01-H7 Discard")
    void discard() {
        PlaylistFormDialog dialog = openCreate();
        dialog.typeName("Gone " + run);
        dialog.close();
        new ConfirmDialog(browser, "Discard this playlist?").click("Discard");
        eventually(() -> assertThat(dialog.isOpen()).isFalse());
        eventually(() -> assertThat(new HomePage(browser).mineCount()).isEqualTo("0 of 20"));
    }

    @Test @Empty @P2
    @DisplayName("UT-CRE-01-E1 Name required")
    void nameRequired() {
        PlaylistFormDialog dialog = openCreate();
        dialog.typeDescription("Only a description.");
        assertThat(dialog.isSubmitDisabled()).isTrue();
    }

    @Test @Empty @P2
    @DisplayName("UT-CRE-01-E2 Name only spaces")
    void nameOnlySpaces() {
        PlaylistFormDialog dialog = openCreate();
        dialog.typeName("   ");
        assertThat(dialog.isSubmitDisabled()).isTrue();
    }

    @Test @Invalid @P2
    @DisplayName("UT-CRE-01-I1 Name max length")
    void nameMaxLength() {
        PlaylistFormDialog dialog = openCreate();
        dialog.typeName("n".repeat(130));
        assertThat(dialog.name()).isEqualTo("n".repeat(120));
        eventually(() -> assertThat(dialog.nameCounter()).isEqualTo("120/120"));
    }

    @Test @Invalid @P2
    @DisplayName("UT-CRE-01-I2 Markup in the name")
    void markupInTheName() {
        String name = "<img src=x onerror=alert(1)> " + run;
        openCreate().typeName(name).submit();
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo(name));
        assertThat(browser.alertOpen()).as("no alert dialog").isFalse();
        assertThat(page.hasInjectedImage()).isFalse();
    }

    @Test @Limit @P3
    @DisplayName("UT-CRE-01-L1 At 20 playlists")
    void at20Playlists() {
        TestUser me = fresh.user();
        me.playlistsUpTo(20, "Bulk");
        browser.signInAs(me, "/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.header().newPlaylistAriaDisabled()).isEqualTo("true"));
        assertThat(home.header().newPlaylistTitle()).isEqualTo(AT_LIMIT);
        home.header().clickNewPlaylist();
        com.oggmont.runlist.uitests.support.wait.Eventually.stays(Duration.ofSeconds(1),
                () -> assertThat(PlaylistFormDialog.create(browser).isOpen()).as("clicking opens nothing").isFalse());
        eventually(() -> assertThat(home.mineCount()).isEqualTo("20 of 20"));
    }

    @Test @Limit @P3
    @DisplayName("UT-CRE-01-L2 20th made elsewhere")
    void twentiethMadeElsewhere() {
        TestUser me = fresh.user();
        me.playlistsUpTo(19, "Bulk");
        PlaylistFormDialog dialog = openCreate(me);
        me.playlist("Elsewhere " + run);
        dialog.typeName("Late " + run).submit();
        eventually(() -> assertThat(dialog.error()).hasValue(AT_LIMIT));
        assertThat(me.ownedPlaylists()).noneMatch(p -> p.name().equals("Late " + run));
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-CRE-01-R1 Create fails")
    void createFails() {
        PlaylistFormDialog dialog = openCreate();
        dialog.typeName("X " + run);
        browser.network().block("*/api/v1/playlists");
        dialog.submit();
        eventually(() -> assertThat(dialog.error()).hasValue("Can't reach the server. Check your connection."));
        assertThat(dialog.isOpen()).isTrue();
        assertThat(dialog.name()).isEqualTo("X " + run);
    }
}
