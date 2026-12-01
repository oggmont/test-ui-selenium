package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * The toast (UI-Design.md § Toasts): one at a time, bottom center, 5 seconds (longer while
 * hovered or focused), sometimes with {@code Undo}. Inside the region named {@code Notification…}.
 */
public final class Toast extends Component {

    private static final By TOAST = Aria.testId("toast");
    private static final By MESSAGE = By.cssSelector("[data-testid='toast-message']");
    private static final By UNDO = Aria.button("Undo");

    public Toast(Browser browser) {
        super(browser);
    }

    private WebElement shown() {
        return findAll(TOAST).stream().filter(WebElement::isDisplayed).findFirst()
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("No toast is shown"));
    }

    public boolean isShown() {
        return isShown(TOAST);
    }

    /** The shown toast's text. Throws (so {@code eventually} retries) while there is none. */
    public String message() {
        return textOf(shown().findElement(MESSAGE));
    }

    public boolean hasUndo() {
        return !shown().findElements(UNDO).isEmpty();
    }

    @Step("Toast: Undo")
    public void clickUndo() {
        browser.waitUntil(d -> {
            WebElement undo = shown().findElement(UNDO);
            undo.click();
            return true;
        });
        browser.slowMo();
    }

    @Step("Hover the toast")
    public void hover() {
        hover(TOAST);
    }

    /**
     * Starts counting the toasts that appear from now on (each is a new element), for "exactly
     * one toast" checks.
     */
    public void startCounting() {
        browser.script("""
                window.__toasts = 0;
                new MutationObserver((records) => {
                  for (const r of records) for (const n of r.addedNodes)
                    if (n.nodeType === 1 && n.matches?.('[data-testid="toast"]')) window.__toasts += 1;
                }).observe(document.body, { childList: true, subtree: true });""");
    }

    public long counted() {
        return ((Number) browser.script("return window.__toasts ?? 0")).longValue();
    }
}
