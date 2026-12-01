package com.oggmont.runlist.uitests.edit;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.components.ConfirmDialog;
import com.oggmont.runlist.uitests.pages.components.PlaylistFormDialog;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Invalid;
import com.oggmont.runlist.uitests.support.tags.KnownIssue;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.RoleCheck;
import com.oggmont.runlist.uitests.support.tags.Stale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Edit
@DisplayName("UT-EDIT-01 Edit details")
class EditDetailsTest extends UiTest {

    private TestUser me;
    private Playlist draft;
    private PlaylistPage page;

    private String name() {
        return "Draft " + run;
    }

    /** fresh's {@code Draft {run}} with {@code Old notes.}, open on its page. */
    private void onDraft() {
        me = fresh.user();
        draft = me.playlist(name(), java.util.List.of(), "Old notes.");
        browser.signInAs(me, draft.path());
        page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo(name()));
    }

    private PlaylistFormDialog openDialog() {
        onDraft();
        page.clickEditDetails();
        PlaylistFormDialog dialog = PlaylistFormDialog.edit(browser);
        dialog.waitOpen();
        eventually(() -> assertThat(dialog.name()).isEqualTo(name()));
        return dialog;
    }

    @Test @Happy @P1
    @DisplayName("UT-EDIT-01-H1 Rename")
    void rename() {
        openDialog().typeName("Final " + run).submit();
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Saved"));
        eventually(() -> assertThat(page.heading()).isEqualTo("Final " + run));
    }

    @Test @Happy @P2
    @DisplayName("UT-EDIT-01-H2 The dialog on open")
    void theDialogOnOpen() {
        PlaylistFormDialog dialog = openDialog();
        assertThat(dialog.description()).isEqualTo("Old notes.");
        assertThat(dialog.isSubmitDisabled()).isTrue();
        assertThat(dialog.note()).isEqualTo("Public while anyone has it as a favorite, private otherwise.");
    }

    @Test @Happy @P2
    @DisplayName("UT-EDIT-01-H3 Change only the description")
    void changeOnlyTheDescription() {
        openDialog().typeDescription("New notes.").submit();
        eventually(() -> assertThat(page.description()).hasValue("New notes."));
        assertThat(page.heading()).isEqualTo(name());
    }

    @Test @Happy @P2
    @DisplayName("UT-EDIT-01-H4 Clear the description")
    void clearTheDescription() {
        PlaylistFormDialog dialog = openDialog();
        dialog.typeDescription("").submit();
        eventually(() -> assertThat(dialog.isOpen()).isFalse());
        eventually(() -> assertThat(page.description()).isEmpty());
    }

    @Test @Happy @P2
    @DisplayName("UT-EDIT-01-H5 From the ⋯ menu")
    void fromTheMoreMenu() {
        onDraft();
        page.headerMenu(name(), "Edit details");
        PlaylistFormDialog dialog = PlaylistFormDialog.edit(browser);
        eventually(() -> assertThat(dialog.name()).isEqualTo(name()));
    }

    @Test @Happy @P2
    @DisplayName("UT-EDIT-01-H6 Discard changes")
    void discardChanges() {
        PlaylistFormDialog dialog = openDialog();
        dialog.typeName("Changed " + run).cancel();
        new ConfirmDialog(browser, "Discard your changes?").click("Discard");
        eventually(() -> assertThat(dialog.isOpen()).isFalse());
        assertThat(page.heading()).isEqualTo(name());
    }

    @Test @Happy @P2
    @DisplayName("UT-EDIT-01-H7 Keep editing")
    void keepEditing() {
        PlaylistFormDialog dialog = openDialog();
        dialog.typeName("Changed " + run).pressEscape();
        new ConfirmDialog(browser, "Discard your changes?").click("Keep editing");
        eventually(() -> assertThat(dialog.name()).isEqualTo("Changed " + run));
    }

    @Test @Empty @P2
    @DisplayName("UT-EDIT-01-E1 Nothing changed")
    void nothingChanged() {
        PlaylistFormDialog dialog = openDialog();
        dialog.typeName(name());
        assertThat(dialog.isSubmitDisabled()).isTrue();
    }

    @Test @Empty @P2
    @DisplayName("UT-EDIT-01-E2 Blank name")
    void blankName() {
        PlaylistFormDialog dialog = openDialog();
        dialog.typeName("   ");
        assertThat(dialog.isSubmitDisabled()).isTrue();
    }

    @Test @Invalid @P2
    @DisplayName("UT-EDIT-01-I1 Name max length")
    void nameMaxLength() {
        PlaylistFormDialog dialog = openDialog();
        dialog.typeName("n".repeat(130));
        assertThat(dialog.name()).isEqualTo("n".repeat(120));
    }

    @Test @Stale @P3 @KnownIssue("F-03")
    @DisplayName("UT-EDIT-01-P1 Changed meanwhile")
    void changedMeanwhile() {
        PlaylistFormDialog dialog = openDialog();
        me.rename(draft.id(), "Renamed " + run);
        dialog.typeName("Mine " + run).submit();
        eventually(() -> assertThat(dialog.error())
                .hasValue("This playlist changed while you were editing. Check the details and save again."));
        assertThat(dialog.name()).isEqualTo("Renamed " + run);
        assertThat(dialog.isSubmitDisabled()).as("Save waits for a change").isTrue();
    }

    @Test @RoleCheck @P2
    @DisplayName("UT-EDIT-01-F1 Not for visitors")
    void notForVisitors() {
        browser.signInAs(data.stranger(), data.plPublic().path());
        PlaylistPage visitor = new PlaylistPage(browser);
        eventually(() -> assertThat(visitor.heading()).isEqualTo("Shown " + run));
        assertThat(visitor.hasEditDetails()).isFalse();
    }
}
