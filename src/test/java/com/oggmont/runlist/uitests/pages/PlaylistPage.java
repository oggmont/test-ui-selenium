package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.pages.components.AddMenu;
import com.oggmont.runlist.uitests.pages.components.SongTable;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import java.util.Optional;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * S7 Playlist: badge, name, owner, description, meta, {@code Favorite}/{@code Favorited},
 * {@code Copy link}, the owner's {@code Edit details} and ⋯ menus, the songs and the
 * {@code n / 20 songs} footer. Also its not-found and load-error states.
 */
public final class PlaylistPage extends Page {

    private static final By FAVORITE = By.xpath("//main//button[@aria-pressed]" + "[normalize-space(.)='Favorite' or normalize-space(.)='Favorited']");
    private static final By COPY_LINK = Aria.button("Copy link");
    private static final By EDIT = Aria.button("Edit details");
    private static final By CAPACITY = Aria.testId("playlist-capacity");
    private static final By SETTLED = By.xpath("//main//h1 | //main//*[@data-testid='empty-state'] | //main//*[@data-testid='error-state']");

    public PlaylistPage(Browser browser) {
        super(browser);
    }

    /** Opens {@code /playlists/{id}} and waits for the page, its not-found state or its load error. */
    @Step("Open playlist {id}")
    public PlaylistPage open(long id) {
        browser.open("/playlists/" + id);
        waitSettled();
        return this;
    }

    public void waitSettled() {
        waitFor(SETTLED, java.time.Duration.ofSeconds(30));
    }

    /** The badge as written (CSS shows it in capitals). */
    public String badge() {
        return text(Aria.testId("playlist-badge"));
    }

    public String ownerHref(String ownerName) {
        return attribute(Aria.link(ownerName), "href");
    }

    @Step("Click the owner")
    public void clickOwner() {
        click(Aria.testId("playlist-owner"));
    }

    public Optional<String> description() {
        return maybe(Aria.testId("playlist-description")).map(Component::textOf);
    }

    public String meta() {
        return text(Aria.testId("playlist-meta"));
    }

    /** "Favorite" or "Favorited". */
    public String favoriteText() {
        return text(FAVORITE);
    }

    public String favoritePressed() {
        return attribute(FAVORITE, "aria-pressed");
    }

    public boolean hasFavorite() {
        return isPresent(FAVORITE);
    }

    @Step("Favorite / Favorited")
    public void clickFavorite() {
        click(FAVORITE);
    }

    @Step("Double-click Favorite")
    public void doubleClickFavorite() {
        doubleClick(FAVORITE);
    }

    public boolean hasCopyLink() {
        return isPresent(COPY_LINK);
    }

    /** {@code aria-disabled} of Copy link ({@code "true"} on a private playlist, else null). */
    public String copyLinkDisabled() {
        return attribute(COPY_LINK, "aria-disabled");
    }

    public String copyLinkTitle() {
        return attribute(COPY_LINK, "title");
    }

    @Step("Copy link")
    public void clickCopyLink() {
        click(COPY_LINK);
    }

    public boolean hasEditDetails() {
        return isPresent(EDIT);
    }

    @Step("Edit details")
    public void clickEditDetails() {
        click(EDIT);
    }

    public boolean hasMoreFor(String name) {
        return isPresent(Aria.button("More for " + name));
    }

    public boolean hasPrivateHint() {
        return isPresent(Aria.text("Private playlists can't be shared. Favorite it to make it public."));
    }

    public boolean hasCapacity() {
        return isPresent(CAPACITY);
    }

    public String capacity() {
        return text(CAPACITY);
    }

    public String full() {
        return text(Aria.testId("playlist-full"));
    }

    public boolean hasFull() {
        return isPresent(Aria.testId("playlist-full"));
    }

    public String more() {
        return text(Aria.testId("playlist-more"));
    }

    public SongTable songs(String playlistName) {
        return new SongTable(browser, "Songs in " + playlistName);
    }

    public AddMenu menu() {
        return new AddMenu(browser);
    }

    /** The header's ⋯ ({@code More for {playlist}}) → an item ({@code Edit details}, {@code Delete playlist}). */
    @Step("⋯ {name} → {item}")
    public void headerMenu(String name, String item) {
        click(Aria.button("More for " + name));
        browser.waitUntil(d -> d.findElements(Aria.menuItem(item)).stream().filter(WebElement::isDisplayed).findFirst()
                .map(e -> {
                    e.click();
                    return true;
                }).orElse(false));
        browser.slowMo();
    }

    /** True when the not-found state shows: "We can't find this playlist" · "It may have been deleted or made private." */
    public boolean isNotFound() {
        return states().hasEmptyState()
                && states().emptyTitle().equals("We can't find this playlist")
                && states().emptyText().equals("It may have been deleted or made private.");
    }

    @Step("Find songs")
    public void clickFindSongs() {
        click(Aria.link("Find songs"));
    }

    /** Clears this tab's session: the next page loads signed out. */
    public void forgetSession() {
        browser.script("sessionStorage.clear()");
    }
}
