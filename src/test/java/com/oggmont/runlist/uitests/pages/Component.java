package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.support.browser.Browser;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.SearchContext;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;

/**
 * Base of every page object and component (a header, a dialog, a section).
 *
 * <p>Two kinds of methods, on purpose:
 * <ul>
 *   <li><b>Reads</b> ({@code text}, {@code count}, {@code isPresent}…) look at the page as it is
 *       right now and never wait. Tests wrap them in {@code eventually(() -> assertThat(…))}, which
 *       retries until the page gets there; a missing element is just another attempt.</li>
 *   <li><b>Actions</b> ({@code click}, {@code type}…) wait until the element can take them.</li>
 * </ul>
 * Page objects never assert: what's expected lives in the tests.
 *
 * <p>Every lookup is relative to {@link #scope()}: the page, or a dialog, a section, a row.
 */
public abstract class Component {

    protected final Browser browser;
    private final By root;

    /** A component of the whole page. */
    protected Component(Browser browser) {
        this(browser, null);
    }

    /** A component inside {@code root} (a section, a dialog, a menu). */
    protected Component(Browser browser, By root) {
        this.browser = browser;
        this.root = root;
    }

    /** Where lookups start: the root element, or the whole page. */
    protected SearchContext scope() {
        return root == null ? browser.driver() : browser.driver().findElement(root);
    }

    /** The root element (for components with one). */
    public WebElement rootElement() {
        if (root == null) {
            throw new IllegalStateException(getClass().getSimpleName() + " has no root");
        }
        return browser.driver().findElement(root);
    }

    /** The root elements now (empty when the component isn't on the page). */
    protected List<WebElement> rootElements() {
        return root == null ? List.of() : browser.driver().findElements(root);
    }

    // ---- reads: now, no waiting ------------------------------------------------------------------

    protected WebElement find(By by) {
        return scope().findElement(by);
    }

    protected List<WebElement> findAll(By by) {
        try {
            return scope().findElements(by);
        } catch (NoSuchElementException e) {
            return List.of(); // the scope itself isn't there
        }
    }

    protected Optional<WebElement> maybe(By by) {
        List<WebElement> found = findAll(by);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    /** True when an element matches, displayed or not. */
    protected boolean isPresent(By by) {
        return !findAll(by).isEmpty();
    }

    /** True when an element matches and is displayed. */
    protected boolean isShown(By by) {
        try {
            return findAll(by).stream().anyMatch(WebElement::isDisplayed);
        } catch (StaleElementReferenceException e) {
            return false;
        }
    }

    /** The element's text as in the DOM (whitespace-normalized, before CSS {@code text-transform}). */
    protected String text(By by) {
        return textOf(find(by));
    }

    protected static String textOf(WebElement element) {
        String text = element.getDomProperty("textContent");
        return text == null ? "" : text.replace(' ', ' ').replaceAll("\\s+", " ").strip();
    }

    protected List<String> texts(By by) {
        return findAll(by).stream().map(Component::textOf).toList();
    }

    /** The texts of the matches that are displayed. */
    protected List<String> shownTexts(By by) {
        return findAll(by).stream().filter(WebElement::isDisplayed).map(Component::textOf).toList();
    }

    protected String attribute(By by, String name) {
        return find(by).getDomAttribute(name);
    }

    protected String value(By by) {
        return find(by).getDomProperty("value");
    }

    /**
     * A field's error (design §7): the element its {@code aria-describedby} names that is an error
     * message. Empty when the field has none.
     */
    protected Optional<String> fieldError(By input) {
        String ids = attribute(input, "aria-describedby");
        if (ids == null) {
            return Optional.empty();
        }
        for (String id : ids.trim().split("\\s+")) {
            List<WebElement> found = browser.driver().findElements(By.xpath("//*[@id=" + com.oggmont.runlist.uitests.support.locate.Aria.literal(id) + "]"));
            if (!found.isEmpty() && "field-error".equals(found.get(0).getDomAttribute("data-testid"))) {
                return Optional.of(textOf(found.get(0)));
            }
        }
        return Optional.empty();
    }

    /** The texts of every element the field's {@code aria-describedby} names. */
    protected List<String> describedTexts(By input) {
        String ids = attribute(input, "aria-describedby");
        if (ids == null || ids.isBlank()) {
            return List.of();
        }
        List<String> texts = new java.util.ArrayList<>();
        for (String id : ids.trim().split("\\s+")) {
            browser.driver().findElements(By.xpath("//*[@id=" + com.oggmont.runlist.uitests.support.locate.Aria.literal(id) + "]"))
                    .forEach(e -> texts.add(textOf(e)));
        }
        return texts;
    }

    /** True when {@code by} is the focused element. */
    protected boolean isFocused(By by) {
        WebElement active = browser.driver().switchTo().activeElement();
        return findAll(by).stream().anyMatch(active::equals);
    }

    // ---- actions: wait until possible ----------------------------------------------------------------

    /** Waits until an element matches and is displayed, and returns it. */
    protected WebElement waitFor(By by) {
        return waitFor(by, browser.timeout());
    }

    protected WebElement waitFor(By by, Duration timeout) {
        try {
            return browser.waiting(timeout).until(d -> {
                for (WebElement element : findAll(by)) {
                    if (element.isDisplayed()) {
                        return element;
                    }
                }
                return null;
            });
        } catch (TimeoutException e) {
            throw new NoSuchElementException("Not shown within " + timeout.toSeconds() + " s: " + by + where(), e);
        }
    }

    /** Waits until nothing matching {@code by} is displayed. */
    protected void waitGone(By by) {
        browser.waiting(browser.timeout()).until(d -> !isShown(by));
    }

    /** Clicks like a person: waits until it's shown and enabled, retries if something covers it briefly. */
    protected void click(By by) {
        waitFor(by);
        try {
            browser.waiting(browser.timeout())
                    .ignoring(ElementClickInterceptedException.class)
                    .until(d -> {
                        WebElement element = findAll(by).stream().filter(WebElement::isDisplayed).findFirst().orElse(null);
                        if (element == null || !element.isEnabled()) {
                            return false;
                        }
                        element.click();
                        return true;
                    });
        } catch (TimeoutException e) {
            throw new IllegalStateException("Couldn't click " + by + where(), e);
        }
        browser.slowMo();
    }

    /**
     * Replaces the field's text by typing, as a person would: React's controlled inputs only see
     * real key events, so the old text is deleted with keys too ({@code clear()} doesn't notify them).
     */
    protected void type(By by, String text) {
        WebElement field = waitFor(by);
        clearByKeys(field);
        if (!text.isEmpty()) {
            field.sendKeys(text);
        }
        browser.slowMo();
    }

    /** Types at the end of the field's current text. */
    protected void append(By by, String text) {
        WebElement field = waitFor(by);
        field.sendKeys(Keys.END, text);
        browser.slowMo();
    }

    protected static void clearByKeys(WebElement field) {
        String current = field.getDomProperty("value");
        if (current != null && !current.isEmpty()) {
            field.sendKeys(Keys.END);
            field.sendKeys(Keys.BACK_SPACE.toString().repeat(current.length()));
        }
    }

    /** Presses a key on the element (focusing it first). */
    protected void press(By by, CharSequence key) {
        waitFor(by).sendKeys(key);
        browser.slowMo();
    }

    /** Presses a key wherever the focus is. */
    public void pressKey(CharSequence key) {
        new Actions(browser.driver()).sendKeys(key).perform();
        browser.slowMo();
    }

    protected void hover(By by) {
        new Actions(browser.driver()).moveToElement(waitFor(by)).perform();
    }

    protected void doubleClick(By by) {
        WebElement element = browser.waiting(browser.timeout()).until(ExpectedConditions.elementToBeClickable(waitFor(by)));
        new Actions(browser.driver()).doubleClick(element).perform();
        browser.slowMo();
    }

    private String where() {
        return root == null ? " on " + browser.path() : " in " + root + " on " + browser.path();
    }
}
