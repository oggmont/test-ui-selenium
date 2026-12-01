package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.Rectangle;

/**
 * {@code New playlist} and {@code Edit details} (S5): one form in a {@code dialog} named by its
 * title. Name (120 characters) and Description (2000), counters, a note, {@code Cancel} and
 * {@code Create} / {@code Save} (plain {@code disabled} while there's nothing to send).
 */
public final class PlaylistFormDialog extends Component {

    private static final By NAME = Aria.field("Name");
    private static final By DESCRIPTION = Aria.field("Description");
    private static final By NOTE = Aria.testId("form-note");
    private static final By ERROR = Aria.alert();
    private static final By CANCEL = Aria.button("Cancel");
    private static final By CLOSE = Aria.button("Close");

    private final String title;
    private final By submit;

    public PlaylistFormDialog(Browser browser, String title) {
        super(browser, Aria.dialog(title));
        this.title = title;
        this.submit = Aria.button(title.equals("Edit details") ? "Save" : "Create");
    }

    /** {@code New playlist}. */
    public static PlaylistFormDialog create(Browser browser) {
        return new PlaylistFormDialog(browser, "New playlist");
    }

    /** {@code Edit details}. */
    public static PlaylistFormDialog edit(Browser browser) {
        return new PlaylistFormDialog(browser, "Edit details");
    }

    public boolean isOpen() {
        return !browser.driver().findElements(Aria.dialog(title)).isEmpty();
    }

    public void waitOpen() {
        browser.waitUntil(d -> isOpen());
    }

    public String name() {
        return value(NAME);
    }

    public String description() {
        return value(DESCRIPTION);
    }

    public boolean isNameFocused() {
        return isFocused(NAME);
    }

    /** From a field: its counter ("14/120"), in the nearest wrapper that has one. */
    private static final By COUNTER = By.xpath("./ancestor::div[.//*[@data-testid='field-counter']][1]//*[@data-testid='field-counter']");

    public String nameCounter() {
        return textOf(find(NAME).findElement(COUNTER));
    }

    public String descriptionCounter() {
        return textOf(find(DESCRIPTION).findElement(COUNTER));
    }

    public String note() {
        return text(NOTE);
    }

    /** The form's error ({@code role="alert"}), e.g. "Can't reach the server. Check your connection." */
    public java.util.Optional<String> error() {
        return maybe(ERROR).map(Component::textOf);
    }

    /** "“{song}” will be the first song." when opened from the add menu. */
    public String firstSongNote() {
        return text(Aria.textStarting("“"));
    }

    public boolean isSubmitDisabled() {
        return find(submit).getDomAttribute("disabled") != null;
    }

    @Step("Name: {name}")
    public PlaylistFormDialog typeName(String name) {
        type(NAME, name);
        return this;
    }

    /** Types at the end of the name, keeping what's there. */
    public PlaylistFormDialog appendName(String text) {
        append(NAME, text);
        return this;
    }

    @Step("Description: {description}")
    public PlaylistFormDialog typeDescription(String description) {
        type(DESCRIPTION, description);
        return this;
    }

    @Step("Submit")
    public void submit() {
        click(submit);
    }

    @Step("Cancel")
    public void cancel() {
        click(CANCEL);
    }

    @Step("Close (✕)")
    public void close() {
        click(CLOSE);
    }

    @Step("Esc")
    public void pressEscape() {
        press(NAME, Keys.ESCAPE);
    }

    /** True when the focused element is inside this dialog. */
    public boolean hasFocusInside() {
        return Boolean.TRUE.equals(browser.script(
                "return Boolean(document.activeElement?.closest('[role=\"dialog\"]'))"));
    }

    /** The dialog's box in CSS pixels (full screen on a phone). */
    public Rectangle box() {
        return rootElement().getRect();
    }
}
