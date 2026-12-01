package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.pages.components.AddMenu;
import com.oggmont.runlist.uitests.pages.components.SongTable;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import java.util.Optional;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;

/**
 * S4 Songs: a random selection (20, {@code Load 20 more}, {@code Shuffle}) or a search as you type
 * (300 ms after the last key, Enter at once; the query lives in the URL).
 */
public final class SongsPage extends Page {

    private static final By SEARCH = By.xpath("//*[@role='search']//input[@aria-label='Search songs']");
    private static final By CLEAR = By.xpath("//*[@role='search']//button" + Aria.named("Clear search"));
    private static final By SHUFFLE = By.xpath("//*[@role='search']//button" + Aria.named("Shuffle"));
    private static final By STATUS = By.xpath("//main//p[@role='status']");

    public SongsPage(Browser browser) {
        super(browser);
    }

    @Step("Open Songs {path}")
    public SongsPage open(String path) {
        browser.open(path);
        waitFor(SEARCH);
        return this;
    }

    public boolean hasIntro() {
        return isPresent(Aria.text("A random handful from the catalog. Search, or shuffle for more."));
    }

    public SongTable random() {
        return new SongTable(browser, "Random songs");
    }

    public SongTable results() {
        return new SongTable(browser, "Search results");
    }

    public AddMenu menu() {
        return new AddMenu(browser);
    }

    @Step("Search: {text}")
    public void search(String text) {
        type(SEARCH, text);
    }

    @Step("Enter in the search box")
    public void pressEnter() {
        press(SEARCH, Keys.ENTER);
    }

    @Step("Esc in the search box")
    public void pressEscape() {
        press(SEARCH, Keys.ESCAPE);
    }

    public String query() {
        return value(SEARCH);
    }

    public boolean isSearchFocused() {
        return isFocused(SEARCH);
    }

    @Step("Clear search (✕)")
    public void clear() {
        click(CLEAR);
    }

    @Step("Shuffle")
    public void shuffle() {
        click(SHUFFLE);
    }

    /** The result count ({@code role="status"}): "N songs match “q”". */
    public Optional<String> status() {
        return maybe(STATUS).map(Component::textOf);
    }

    public String statusRole() {
        return attribute(STATUS, "role");
    }

    @Step("Load 20 more")
    public void loadMore() {
        click(Aria.button("Load 20 more"));
    }

    @Step("Load more results")
    public void loadMoreResults() {
        click(Aria.button("Load more results"));
    }

    public boolean hasLoadMoreResults() {
        return isPresent(Aria.button("Load more results"));
    }

    /** Waits for the row, then opens its add menu. */
    @Step("Open the add menu of {title} by {artist}")
    public AddMenu openAddMenu(String title, String artist) {
        browser.waitUntil(d -> results().hasRow(title, artist));
        results().clickAdd(title, artist);
        AddMenu menu = menu();
        menu.waitOpen();
        return menu;
    }
}
