package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.pages.components.GuestHeader;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.pages.components.States;
import com.oggmont.runlist.uitests.pages.components.TabBar;
import com.oggmont.runlist.uitests.pages.components.Toast;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import org.openqa.selenium.By;

/** A screen: what every screen has (headers, tab bar, toast, states, its level-1 heading). */
public abstract class Page extends Component {

    protected static final By H1 = By.xpath("//main//h1");

    protected Page(Browser browser) {
        super(browser);
    }

    public Header header() {
        return new Header(browser);
    }

    public GuestHeader guestHeader() {
        return new GuestHeader(browser);
    }

    public TabBar tabBar() {
        return new TabBar(browser);
    }

    public Toast toast() {
        return new Toast(browser);
    }

    public States states() {
        return new States(browser);
    }

    /** The level-1 heading's text (the screen's title). */
    public String heading() {
        return text(H1);
    }

    public boolean hasHeading() {
        return isPresent(H1);
    }

    /** Waits until the screen's level-1 heading is shown. */
    public void waitForHeading() {
        waitFor(H1);
    }

    /** True when a link with this name is on the page. */
    public boolean hasLink(String name) {
        return isPresent(Aria.link(name));
    }

    public boolean hasButton(String name) {
        return isPresent(Aria.button(name));
    }

    /** True when any button's accessible name starts with {@code prefix} ("More for ", "Add "). */
    public boolean hasButtonStarting(String prefix) {
        return isPresent(Aria.buttonStarting(prefix));
    }

    /** {@code document.documentElement.scrollWidth - innerWidth}: positive means sideways scroll. */
    public long horizontalOverflow() {
        return ((Number) browser.script("return document.documentElement.scrollWidth - window.innerWidth")).longValue();
    }

    /** True while something on the page still loads (skeletons, dimmed lists). */
    public boolean isLoading() {
        return isPresent(By.cssSelector("[aria-busy='true']"));
    }

    /** True when an {@code <img src="x">} exists: markup that was rendered instead of shown as text. */
    public boolean hasInjectedImage() {
        return isPresent(By.cssSelector("img[src='x']"));
    }

    /** True when any confirmation ({@code alertdialog}) is open. */
    public boolean hasConfirmation() {
        return isPresent(Aria.role("alertdialog"));
    }
}
