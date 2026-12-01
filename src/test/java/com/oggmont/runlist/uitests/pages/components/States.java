package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import org.openqa.selenium.By;

/**
 * The empty and error states of a screen or a section: an empty state says what goes here and
 * offers one action; an error says what failed, with {@code Try again}, and stays in its section.
 */
public final class States extends Component {

    private static final By EMPTY_TITLE = Aria.testId("empty-title");
    private static final By EMPTY_TEXT = Aria.testId("empty-text");
    private static final By ERROR = Aria.testId("error-state");
    private static final By ERROR_MESSAGE = Aria.testId("error-message");
    private static final By TRY_AGAIN = Aria.button("Try again");

    /** The states of the whole page. */
    public States(Browser browser) {
        super(browser, By.xpath("//main"));
    }

    /** The states inside one section ({@code scope}). */
    public States(Browser browser, By scope) {
        super(browser, scope);
    }

    public String emptyTitle() {
        return text(EMPTY_TITLE);
    }

    public String emptyText() {
        return text(EMPTY_TEXT);
    }

    public boolean hasEmptyState() {
        return isPresent(EMPTY_TITLE);
    }

    public String errorMessage() {
        return text(ERROR_MESSAGE);
    }

    public boolean hasError() {
        return isPresent(ERROR);
    }

    public boolean hasTryAgain() {
        return isPresent(TRY_AGAIN);
    }

    @Step("Try again")
    public void tryAgain() {
        click(TRY_AGAIN);
    }

    /** True when the empty state has a link or button with this name (its one action). */
    public boolean hasAction(String name) {
        return isPresent(By.xpath(".//*[@data-testid='empty-state']//*[self::a or self::button]" + Aria.named(name)));
    }

    @Step("Empty state: {name}")
    public void clickAction(String name) {
        click(By.xpath(".//*[@data-testid='empty-state']//*[self::a or self::button]" + Aria.named(name)));
    }
}
