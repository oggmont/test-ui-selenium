package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * A table of songs: {@code Songs for you}, {@code Random songs}, {@code Search results} or
 * {@code Songs in {playlist}}. Each song is a {@code row}; the cells are read through their
 * {@code data-testid}s (docs/SELECTORS.md), all rows in one browser call.
 */
public final class SongTable extends Component {

    /** One row as shown: number, title, the phone's second line, artist, album, time, its buttons. */
    public record Row(String number, String title, String sub, String artist, String album, String time,
                      boolean titleShown, boolean subShown, boolean artistShown, List<String> buttons) {
    }

    private static final String READ_ROWS = """
            const shown = (el) => !!el && el.getClientRects().length > 0 && getComputedStyle(el).visibility !== 'hidden';
            const text = (row, id) => (row.querySelector(`[data-testid="${id}"]`)?.textContent ?? '').replace(/\\s+/g, ' ').trim();
            return [...arguments[0].querySelectorAll('[data-testid="song-row"]')].map((row) => ({
              number: text(row, 'song-number'), title: text(row, 'song-title'), sub: text(row, 'song-sub'),
              artist: text(row, 'song-artist'), album: text(row, 'song-album'), time: text(row, 'song-time'),
              titleShown: shown(row.querySelector('[data-testid="song-title"]')),
              subShown: shown(row.querySelector('[data-testid="song-sub"]')),
              artistShown: shown(row.querySelector('[data-testid="song-artist"]')),
              buttons: [...row.querySelectorAll('button')].map((b) => b.getAttribute('aria-label') ?? b.textContent.trim()),
            }));""";

    private final String name;

    public SongTable(Browser browser, String name) {
        super(browser, Aria.table(name));
        this.name = name;
    }

    public boolean isPresent() {
        return !browser.driver().findElements(Aria.table(name)).isEmpty();
    }

    /** {@code aria-busy}: "true" while a new sample loads (the old rows stay, dimmed). */
    public String busy() {
        return rootElement().getDomAttribute("aria-busy");
    }

    @SuppressWarnings("unchecked")
    public List<Row> rows() {
        List<Map<String, Object>> raw = (List<Map<String, Object>>) browser.script(READ_ROWS, rootElement());
        return raw.stream().map(m -> new Row(
                (String) m.get("number"), (String) m.get("title"), (String) m.get("sub"),
                (String) m.get("artist"), (String) m.get("album"), (String) m.get("time"),
                (Boolean) m.get("titleShown"), (Boolean) m.get("subShown"), (Boolean) m.get("artistShown"),
                (List<String>) m.get("buttons"))).toList();
    }

    public int rowCount() {
        return findAll(Aria.testId("song-row")).size();
    }

    public List<String> titles() {
        return rows().stream().map(Row::title).toList();
    }

    public List<Integer> numbers() {
        return rows().stream().map(r -> Integer.parseInt(r.number())).toList();
    }

    /** The column headers' text (as in the DOM; CSS shows them in capitals). */
    public List<String> headers() {
        return texts(By.xpath(".//*[@role='columnheader']")).stream().filter(t -> !t.equals("Actions")).toList();
    }

    public boolean hasColumnHeaderShown(String text) {
        return findAll(By.xpath(".//*[@role='columnheader']")).stream()
                .anyMatch(h -> textOf(h).equals(text) && h.isDisplayed());
    }

    /** True when a row has this title (and an artist containing {@code artist}, if given). */
    public boolean hasRow(String title, String artist) {
        return rows().stream().anyMatch(r -> r.title().equals(title) && (artist == null || r.artist().contains(artist)));
    }

    public boolean hasRow(String title) {
        return hasRow(title, null);
    }

    private static String rowPath(String title, String artist) {
        String row = ".//*[@data-testid='song-row'][.//*[@data-testid='song-title' and normalize-space(.)=" + Aria.literal(title) + "]]";
        if (artist != null) {
            row += "[.//*[@data-testid='song-artist' and contains(normalize-space(.), " + Aria.literal(artist) + ")]]";
        }
        return row;
    }

    private static By addButton(String title, String artist) {
        return By.xpath(rowPath(title, artist) + "//button" + Aria.named("Add " + title + " to a playlist"));
    }

    @Step("Add {title} to a playlist (open the menu)")
    public void clickAdd(String title, String artist) {
        click(addButton(title, artist));
    }

    /** Clicks Add on the row at {@code index} (0-based) and returns that row's title. */
    @Step("Add the song in row {index} to a playlist (open the menu)")
    public String clickAddAt(int index) {
        String title = rows().get(index).title();
        click(addButton(title, null));
        return title;
    }

    /** Focuses a row's Add button without clicking it (keyboard cases). */
    public void focusAdd(String title, String artist) {
        browser.script("arguments[0].focus()", waitFor(addButton(title, artist)));
    }

    public boolean isAddFocused(String title, String artist) {
        return isFocused(addButton(title, artist));
    }

    /** The owner's row menu: {@code More for {song}} → {@code Remove from playlist}. */
    @Step("Remove {title} from the playlist")
    public void remove(String title) {
        click(By.xpath(rowPath(title, null) + "//button" + Aria.named("More for " + title)));
        browser.waitUntil(d -> d.findElements(Aria.menuItem("Remove from playlist")).stream().filter(WebElement::isDisplayed)
                .findFirst().map(e -> {
                    e.click();
                    return true;
                }).orElse(false));
        browser.slowMo();
    }
}
