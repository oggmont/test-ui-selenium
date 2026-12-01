package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.pages.components.CardList;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import org.openqa.selenium.By;

/** S8 Profile: avatar, name, {@code @username · Country}, Edit profile (disabled), favorites, Log out (phone). */
public final class ProfilePage extends Page {

    private static final By LOG_OUT = By.xpath("//main//button" + Aria.named("Log out"));
    private static final By SECTION = Aria.testId("section-profile-favorites");

    public ProfilePage(Browser browser) {
        super(browser);
    }

    @Step("Open the profile of {username}")
    public ProfilePage open(String username) {
        browser.open("/u/" + username);
        waitFor(By.xpath("//main//h1 | //main//*[@data-testid='empty-state'] | //main//*[@data-testid='error-state']"));
        return this;
    }

    public String avatar() {
        return text(By.xpath("//main//*[@data-testid='avatar']"));
    }

    public String handle() {
        return text(Aria.testId("profile-handle"));
    }

    public boolean hasEditProfile() {
        return isPresent(Aria.button("Edit profile"));
    }

    public String editProfileDisabled() {
        return attribute(Aria.button("Edit profile"), "aria-disabled");
    }

    public String hint() {
        return text(Aria.testId("profile-hint"));
    }

    public boolean hasLogOut() {
        return isPresent(LOG_OUT);
    }

    public boolean isLogOutShown() {
        return isShown(LOG_OUT);
    }

    @Step("Log out (profile)")
    public void logOut() {
        click(LOG_OUT);
    }

    public String favoritesCount() {
        return textOf(find(SECTION).findElement(Aria.testId("section-count")));
    }

    public CardList favorites() {
        return new CardList(browser, "Favorite playlists");
    }

    @Step("Heart: {label}")
    public void clickHeart(String label) {
        click(Aria.button(label));
    }
}
