package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;

/**
 * A confirmation: an {@code alertdialog} named by its title ({@code Delete {name}?},
 * {@code Discard this playlist?}, {@code Remove {name} from favorites?}…), with Cancel and the
 * primary action.
 */
public final class ConfirmDialog extends Component {

    private final String title;

    public ConfirmDialog(Browser browser, String title) {
        super(browser, Aria.alertDialog(title));
        this.title = title;
    }

    public boolean isOpen() {
        return !browser.driver().findElements(Aria.alertDialog(title)).isEmpty();
    }

    /** Is any confirmation open (whatever its title)? */
    public static boolean anyOpen(Browser browser) {
        return !browser.driver().findElements(Aria.role("alertdialog")).isEmpty();
    }

    /** Title, body and buttons, as one text. */
    public String text() {
        return textOf(rootElement());
    }

    public boolean hasButton(String name) {
        return isPresent(Aria.button(name));
    }

    @Step("Confirmation: {name}")
    public void click(String name) {
        click(Aria.button(name));
    }
}
