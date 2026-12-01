package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;

/**
 * A grid of playlist cards: a {@code list} named after its section ({@code Your favorites},
 * {@code Playlists}, …). A card is one link (its {@code title} is the full name) and a heart
 * button with {@code aria-pressed}; empty favorite slots are links of their own.
 */
public final class CardList extends Component {

    /** One card as shown. */
    public record Card(String name, String meta, String href, String heartLabel, String heartPressed,
                       String heartTag) {
    }

    private static final String READ_CARDS = """
            const text = (el) => (el?.textContent ?? '').replace(/\\s+/g, ' ').trim();
            return [...arguments[0].querySelectorAll('[data-testid="playlist-card"]')].map((card) => {
              const heart = card.querySelector('button[aria-pressed]');
              return {
                name: text(card.querySelector('[data-testid="card-name"]')),
                meta: text(card.querySelector('[data-testid="card-meta"]')),
                href: card.querySelector('a')?.getAttribute('href') ?? '',
                heartLabel: heart?.getAttribute('aria-label') ?? '',
                heartPressed: heart?.getAttribute('aria-pressed') ?? '',
                heartTag: heart?.tagName.toLowerCase() ?? '',
              };
            });""";

    private static final By EMPTY_SLOT = Aria.link("Empty favorite slot: find a playlist");
    private static final By CARD = Aria.testId("playlist-card");

    /** The list named {@code name} on the page. */
    public CardList(Browser browser, String name) {
        super(browser, Aria.list(name));
    }

    @SuppressWarnings("unchecked")
    public List<Card> cards() {
        List<org.openqa.selenium.WebElement> lists = rootElements();
        if (lists.isEmpty()) {
            return List.of(); // no list at all (e.g. replaced by the empty state): no cards
        }
        List<Map<String, String>> raw = (List<Map<String, String>>) browser.script(READ_CARDS, lists.get(0));
        return raw.stream().map(m -> new Card(m.get("name"), m.get("meta"), m.get("href"), m.get("heartLabel"),
                m.get("heartPressed"), m.get("heartTag"))).toList();
    }

    public int count() {
        return findAll(CARD).size();
    }

    public List<String> names() {
        return cards().stream().map(Card::name).toList();
    }

    public boolean has(String name) {
        return names().contains(name);
    }

    public Card card(String name) {
        return cards().stream().filter(c -> c.name().equals(name)).findFirst()
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("No card " + name));
    }

    public int emptySlots() {
        return findAll(EMPTY_SLOT).size();
    }

    @Step("Click an empty favorite slot")
    public void clickEmptySlot() {
        click(EMPTY_SLOT);
    }

    private static String cardPath(String name) {
        return ".//*[@data-testid='playlist-card'][.//*[@data-testid='card-name' and normalize-space(.)=" + Aria.literal(name) + "]]";
    }

    @Step("Open the card {name}")
    public void open(String name) {
        click(By.xpath(cardPath(name) + "//a"));
    }

    @Step("Heart on the card {name}")
    public void clickHeart(String name) {
        click(By.xpath(cardPath(name) + "//button[@aria-pressed]"));
    }

    /** Opens the first card and returns its name. */
    @Step("Open the first card")
    public String openFirst() {
        String name = cards().get(0).name();
        open(name);
        return name;
    }

    /** Clicks the first card's heart and returns the card's name. */
    @Step("Heart on the first card")
    public String clickFirstHeart() {
        String name = cards().get(0).name();
        clickHeart(name);
        return name;
    }

    /** Where each card is (CSS pixels), for layout checks. */
    public List<Rectangle> boxes() {
        return findAll(CARD).stream().map(e -> e.getRect()).toList();
    }
}
