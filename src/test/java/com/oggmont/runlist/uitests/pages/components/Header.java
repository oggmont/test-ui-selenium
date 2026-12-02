package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * The signed-in header (UI-Test-Design.md §7): logo {@code Runlist, Home}, navigation
 * {@code Main}, {@code New playlist} and the {@code Account menu}. On a phone the links move to
 * the {@link TabBar} and only the logo and + stay.
 */
public final class Header extends Component {

    private static final By NAV = Aria.navigation("Main");
    private static final By NEW_PLAYLIST = Aria.button("New playlist");
    // "Account menu, AG": the name also holds the initials the button shows (UI-Design.md D-17).
    private static final By ACCOUNT_MENU = Aria.buttonStarting("Account menu");
    private static final By MENU_LABEL = Aria.testId("account-menu-label");

    public Header(Browser browser) {
        super(browser, By.xpath("//header"));
    }

    public boolean isAccountMenuShown() {
        return isShown(ACCOUNT_MENU);
    }

    public boolean hasAccountMenu() {
        return isPresent(ACCOUNT_MENU);
    }

    public boolean isNavShown() {
        return isShown(NAV);
    }

    public boolean hasNav() {
        return isPresent(NAV);
    }

    public boolean hasNewPlaylist() {
        return isPresent(NEW_PLAYLIST);
    }

    public boolean isNewPlaylistShown() {
        return isShown(NEW_PLAYLIST);
    }

    /** {@code aria-disabled} of New playlist ({@code "true"} at 20 playlists, else null). */
    public String newPlaylistAriaDisabled() {
        return attribute(NEW_PLAYLIST, "aria-disabled");
    }

    public String newPlaylistTitle() {
        return attribute(NEW_PLAYLIST, "title");
    }

    /** New playlist's width in CSS pixels (a + on compact headers). */
    public int newPlaylistWidth() {
        return find(NEW_PLAYLIST).getRect().getWidth();
    }

    @Step("Click New playlist")
    public void clickNewPlaylist() {
        click(NEW_PLAYLIST);
    }

    /** Focuses New playlist without clicking (a keyboard user's starting point). */
    public void focusNewPlaylist() {
        browser.script("arguments[0].focus()", waitFor(NEW_PLAYLIST));
    }

    public boolean isNewPlaylistFocused() {
        return isFocused(NEW_PLAYLIST);
    }

    private static By navLink(String name) {
        return By.xpath("//nav[@aria-label='Main']//a[@href]" + Aria.named(name));
    }

    @Step("Header: {name}")
    public void clickNavLink(String name) {
        click(navLink(name));
    }

    /** {@code aria-current} of a Main link ({@code "page"} for the current screen, else null). */
    public String navLinkCurrent(String name) {
        return attribute(navLink(name), "aria-current");
    }

    public boolean hasNavLink(String name) {
        return isPresent(navLink(name));
    }

    /** True when the Main link shows its icon (wide headers only). */
    public boolean isNavIconShown(String name) {
        return find(navLink(name)).findElements(By.tagName("svg")).stream().anyMatch(WebElement::isDisplayed);
    }

    /** The links in the Main navigation. */
    public int navLinkCount() {
        return findAll(By.xpath(".//nav[@aria-label='Main']//a[@href]")).size();
    }

    /** Every link in the header (logo and navigation). */
    public int linkCount() {
        return findAll(By.xpath(".//a[@href]")).size();
    }

    @Step("Click the logo")
    public void clickLogo() {
        click(Aria.link("Runlist, Home"));
    }

    @Step("Open the account menu")
    public void openAccountMenu() {
        click(ACCOUNT_MENU);
        browser.waitUntil(d -> !d.findElements(MENU_LABEL).isEmpty());
    }

    /** The account menu's label: display name and {@code @username}. */
    public String accountMenuLabel() {
        return textOf(browser.driver().findElement(MENU_LABEL));
    }

    @Step("Account menu → Log out")
    public void logOut() {
        openAccountMenu();
        clickInMenu("Log out");
    }

    @Step("Account menu → My profile")
    public void goToMyProfile() {
        openAccountMenu();
        clickInMenu("My profile");
    }

    /** The menu is rendered outside the header (a portal): look for its items in the whole page. */
    private void clickInMenu(String item) {
        browser.waitUntil(d -> d.findElements(Aria.menuItem(item)).stream().filter(WebElement::isDisplayed).findFirst()
                .map(e -> {
                    e.click();
                    return true;
                }).orElse(false));
        browser.slowMo();
    }
}
