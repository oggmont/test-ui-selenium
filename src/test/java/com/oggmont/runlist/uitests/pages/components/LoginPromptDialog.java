package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;

/** Signed out, an action that needs an account (U2): dialog {@code Log in to favorite playlists}. */
public final class LoginPromptDialog extends Component {

    private static final String TITLE = "Log in to favorite playlists";

    public LoginPromptDialog(Browser browser) {
        super(browser, Aria.dialog(TITLE));
    }

    public boolean isOpen() {
        return !browser.driver().findElements(Aria.dialog(TITLE)).isEmpty();
    }

    public String text() {
        return textOf(rootElement());
    }

    public boolean hasLink(String name) {
        return isPresent(Aria.link(name));
    }

    @Step("Log in to favorite: Log in")
    public void clickLogIn() {
        click(Aria.link("Log in"));
    }
}
