package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.pages.components.CardList;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;

/** S6 Discover: other people's public playlists (12 at a time), Shuffle, Load more, the favorites count. */
public final class DiscoverPage extends Page {

    public DiscoverPage(Browser browser) {
        super(browser);
    }

    @Step("Open Discover")
    public DiscoverPage open() {
        browser.open("/discover");
        waitForHeading();
        return this;
    }

    /** "Public playlists from other people. Your favorites: 0 of 5" */
    public String intro() {
        return text(Aria.textStarting("Public playlists from other people."));
    }

    public String favoritesCount() {
        return text(Aria.testId("discover-favorite-count"));
    }

    public CardList cards() {
        return new CardList(browser, "Playlists");
    }

    @Step("Shuffle")
    public void shuffle() {
        click(Aria.button("Shuffle"));
    }

    @Step("Load more")
    public void loadMore() {
        click(Aria.button("Load more"));
    }
}
