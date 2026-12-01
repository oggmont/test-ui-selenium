package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.pages.components.CardList;
import com.oggmont.runlist.uitests.pages.components.SongTable;
import com.oggmont.runlist.uitests.pages.components.States;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import java.util.List;
import org.openqa.selenium.By;

/**
 * S3 Home: the greeting and four sections, each loading (and failing) on its own: Your favorites,
 * Songs for you, Playlists to discover, Your other playlists.
 */
public final class HomePage extends Page {

    private static final By FAVORITES = Aria.testId("section-favorites");
    private static final By SONGS = Aria.testId("section-songs");
    private static final By DISCOVER = Aria.testId("section-discover");
    private static final By MINE = Aria.testId("section-mine");

    public HomePage(Browser browser) {
        super(browser);
    }

    @Step("Open Home")
    public HomePage open() {
        browser.open("/");
        waitForHeading();
        return this;
    }

    /** "Good morning, Sofía" (or afternoon/evening). */
    public String greeting() {
        return heading();
    }

    public List<String> sectionHeadings() {
        return texts(By.xpath("//main//h2"));
    }

    private String countOf(By section) {
        return textOf(find(section).findElement(Aria.testId("section-count")));
    }

    // ---- Your favorites

    public String favoritesCount() {
        return countOf(FAVORITES);
    }

    public String favoritesNote() {
        return textOf(find(FAVORITES).findElement(Aria.textStarting("Favorite up to 5 playlists.")));
    }

    public CardList favorites() {
        return new CardList(browser, "Your favorites");
    }

    public States favoritesState() {
        return new States(browser, FAVORITES);
    }

    // ---- Songs for you

    public SongTable songs() {
        return new SongTable(browser, "Songs for you");
    }

    public States songsState() {
        return new States(browser, SONGS);
    }

    @Step("Songs for you: Shuffle")
    public void shuffleSongs() {
        click(By.xpath("//*[@data-testid='section-songs']//button" + Aria.named("Shuffle")));
    }

    @Step("Songs for you: See all →")
    public void seeAllSongs() {
        click(By.xpath("//*[@data-testid='section-songs']//a" + Aria.named("See all →")));
    }

    // ---- Playlists to discover

    public CardList discover() {
        return new CardList(browser, "Playlists to discover");
    }

    public States discoverState() {
        return new States(browser, DISCOVER);
    }

    @Step("Playlists to discover: See all →")
    public void seeAllDiscover() {
        click(By.xpath("//*[@data-testid='section-discover']//a" + Aria.named("See all →")));
    }

    // ---- Your other playlists

    public String mineCount() {
        return countOf(MINE);
    }

    public boolean hasMineNote() {
        return isPresent(By.xpath("//*[@data-testid='section-mine']//*[normalize-space(.)="
                + "'Private unless someone has them as a favorite. Favorite one to make it public.']"));
    }

    public CardList mine() {
        return new CardList(browser, "Your other playlists");
    }

    public States mineState() {
        return new States(browser, MINE);
    }

    @Step("Your other playlists: New playlist")
    public void clickMineNewPlaylist() {
        click(By.xpath("//*[@data-testid='section-mine']//button" + Aria.named("New playlist")));
    }

    /** A favorite heart anywhere on Home, by its accessible name. */
    @Step("Heart: {label}")
    public void clickHeart(String label) {
        click(Aria.button(label));
    }
}
