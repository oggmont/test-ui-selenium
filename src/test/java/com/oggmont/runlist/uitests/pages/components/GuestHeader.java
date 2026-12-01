package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import org.openqa.selenium.By;

/** The signed-out header on a public page: link {@code Runlist} (to Login), {@code Log in}, {@code Sign up}. */
public final class GuestHeader extends Component {

    public GuestHeader(Browser browser) {
        super(browser, By.xpath("//header"));
    }

    public boolean hasLogo() {
        return isPresent(Aria.link("Runlist"));
    }

    public boolean hasLogIn() {
        return isPresent(Aria.link("Log in"));
    }

    public boolean isLogInShown() {
        return isShown(Aria.link("Log in"));
    }

    public boolean hasSignUp() {
        return isPresent(Aria.link("Sign up"));
    }

    @Step("Guest header: Sign up")
    public void clickSignUp() {
        click(Aria.link("Sign up"));
    }

    @Step("Guest header: logo")
    public void clickLogo() {
        click(Aria.link("Runlist"));
    }
}
