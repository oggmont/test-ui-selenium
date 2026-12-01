package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import org.openqa.selenium.By;

/**
 * The phone's bottom tab bar, navigation {@code Tabs}: Home, Songs, Discover, Me. It is in the DOM
 * at every width (hidden by CSS from 640 px up), so "is there" means displayed.
 */
public final class TabBar extends Component {

    private static final By NAV = Aria.navigation("Tabs");

    public TabBar(Browser browser) {
        super(browser);
    }

    private static By tab(String name) {
        return By.xpath("//nav[@aria-label='Tabs']//a[@href]" + Aria.named(name));
    }

    public boolean isShown() {
        return isShown(NAV);
    }

    public boolean isPresent() {
        return isPresent(NAV);
    }

    public boolean isTabShown(String name) {
        return isShown(tab(name));
    }

    @Step("Tab {name}")
    public void clickTab(String name) {
        click(tab(name));
    }

    /** {@code aria-current} of a tab ({@code "page"} for the current one). */
    public String tabCurrent(String name) {
        return attribute(tab(name), "aria-current");
    }
}
