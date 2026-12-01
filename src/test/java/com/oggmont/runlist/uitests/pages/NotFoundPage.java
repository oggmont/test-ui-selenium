package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;

/** The not-found page ({@code *}) and the routes' last-resort error ("Something went wrong"). */
public final class NotFoundPage extends Page {

    public NotFoundPage(Browser browser) {
        super(browser);
    }

    public String title() {
        return text(Aria.testId("empty-title"));
    }

    public String text() {
        return text(Aria.testId("empty-text"));
    }

    public boolean hasGoHome() {
        return isPresent(Aria.link("Go to Home"));
    }

    @Step("Go to Home")
    public void goHome() {
        click(Aria.link("Go to Home"));
    }
}
