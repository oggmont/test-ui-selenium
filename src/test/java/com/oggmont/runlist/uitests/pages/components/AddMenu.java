package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;

/**
 * The add menu (UI-Design.md § Add to playlist): {@code Add “{song}” to}, then {@code Last used},
 * then {@code All playlists (A–Z)} with each playlist's status ({@code 0/20}, {@code Full},
 * {@code ✓ Added}), a {@code Filter playlists} box from 8 playlists, and {@code New playlist}.
 * It renders outside the row (a portal), as a bottom sheet on phones.
 */
public final class AddMenu extends Component {

    /** One entry: the playlist's name, its status and whether it can be picked. */
    public record Item(String name, String status, boolean disabled) {
    }

    private static final By MENU = Aria.testId("add-menu");
    private static final By ITEM = Aria.testId("add-menu-item");
    private static final By MESSAGE = Aria.testId("add-menu-message");
    private static final By FILTER = Aria.field("Filter playlists");

    private static final String READ_ITEMS = """
            const text = (el) => (el?.textContent ?? '').replace(/\\s+/g, ' ').trim();
            return [...arguments[0].querySelectorAll('[data-testid="add-menu-item"]')].map((item) => ({
              name: text(item.querySelector('[data-testid="add-menu-name"]')),
              status: text(item.querySelector('[data-testid="add-menu-status"]')),
              disabled: item.getAttribute('aria-disabled') === 'true',
            }));""";

    public AddMenu(Browser browser) {
        super(browser, MENU);
    }

    public boolean isOpen() {
        return browser.driver().findElements(MENU).stream().anyMatch(WebElement::isDisplayed);
    }

    public void waitOpen() {
        browser.waitUntil(d -> isOpen());
    }

    /** "Add “{song}” to" */
    public String title() {
        return text(Aria.textStarting("Add “"));
    }

    @SuppressWarnings("unchecked")
    public List<Item> items() {
        List<Map<String, Object>> raw = (List<Map<String, Object>>) browser.script(READ_ITEMS, rootElement());
        return raw.stream().map(m -> new Item((String) m.get("name"), (String) m.get("status"), (Boolean) m.get("disabled"))).toList();
    }

    public List<String> names() {
        return items().stream().map(Item::name).toList();
    }

    /** The A–Z entry of a playlist (the last one: a Last used entry comes first). */
    public Item item(String name) {
        List<Item> matches = items().stream().filter(i -> i.name().equals(name)).toList();
        if (matches.isEmpty()) {
            throw new org.openqa.selenium.NoSuchElementException("No menu entry " + name);
        }
        return matches.get(matches.size() - 1);
    }

    public long entriesFor(String name) {
        return items().stream().filter(i -> i.name().equals(name)).count();
    }

    public String message() {
        return text(MESSAGE);
    }

    public boolean hasGroup(String label) {
        return isPresent(Aria.text(label));
    }

    public boolean hasNewPlaylist() {
        return isPresent(Aria.menuItem("New playlist"));
    }

    public boolean hasTryAgain() {
        return isPresent(Aria.button("Try again"));
    }

    public boolean isFilterFocused() {
        return isFocused(FILTER);
    }

    @Step("Filter playlists: {text}")
    public void filter(String text) {
        type(FILTER, text);
    }

    /** Picks a playlist (its A–Z entry). */
    @Step("Pick {name}")
    public void pick(String name) {
        By entry = By.xpath(".//*[@data-testid='add-menu-item'][.//*[@data-testid='add-menu-name' and normalize-space(.)="
                + Aria.literal(name) + "]]");
        waitFor(entry);
        List<WebElement> entries = findAll(entry);
        entries.get(entries.size() - 1).click();
        browser.slowMo();
    }

    @Step("Add menu: New playlist")
    public void clickNewPlaylist() {
        click(Aria.menuItem("New playlist"));
    }

    @Step("Esc")
    public void pressEscape() {
        pressKey(Keys.ESCAPE);
    }

    public Rectangle box() {
        return rootElement().getRect();
    }
}
