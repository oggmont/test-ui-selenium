package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import java.util.List;
import java.util.Optional;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.ui.Select;

/** S2 Sign up: Name, Username (suggested), Email, Password, Country (optional), {@code Create account}. */
public final class SignupPage extends Page {

    private static final By NAME = Aria.field("Name");
    private static final By USERNAME = Aria.field("Username");
    private static final By EMAIL = Aria.field("Email");
    private static final By PASSWORD = Aria.field("Password");
    private static final By COUNTRY = Aria.field("Country");
    private static final By SUBMIT = By.xpath("//form[@aria-label='Create your account']//button[@type='submit']");
    private static final By BANNER = By.xpath("//form[@aria-label='Create your account']//*[@role='alert']");

    /** The values of one sign-up; {@code country} is the option's text ("Mexico") or null. */
    public record Values(String name, String username, String email, String password, String country) {
        public Values withUsername(String value) {
            return new Values(name, value, email, password, country);
        }

        public Values withEmail(String value) {
            return new Values(name, username, value, password, country);
        }

        public Values withName(String value) {
            return new Values(value, username, email, password, country);
        }

        public Values withCountry(String value) {
            return new Values(name, username, email, password, value);
        }
    }

    public SignupPage(Browser browser) {
        super(browser);
    }

    @Step("Open Sign up")
    public SignupPage open() {
        browser.open("/signup");
        waitFor(NAME);
        return this;
    }

    @Step("Fill the sign-up form: {values}")
    public SignupPage fill(Values values) {
        type(NAME, values.name());
        type(USERNAME, values.username());
        type(EMAIL, values.email());
        type(PASSWORD, values.password());
        if (values.country() != null) {
            browser.waitUntil(d -> countryOptions().contains(values.country()));
            new Select(find(COUNTRY)).selectByVisibleText(values.country());
        }
        return this;
    }

    @Step("Create account")
    public void submit() {
        click(SUBMIT);
    }

    public void typeName(String text) {
        append(NAME, text);
    }

    public void typeUsername(String text) {
        type(USERNAME, text);
    }

    public void appendUsername(String text) {
        append(USERNAME, text);
    }

    public void typeEmail(String text) {
        type(EMAIL, text);
    }

    public void typePassword(String text) {
        type(PASSWORD, text);
    }

    /** Leaves the focused field with Tab (the on-blur checks). */
    @Step("Tab")
    public void tab() {
        pressKey(Keys.TAB);
    }

    public String username() {
        return value(USERNAME);
    }

    public String email() {
        return value(EMAIL);
    }

    public String usernameInvalid() {
        return attribute(USERNAME, "aria-invalid");
    }

    public List<String> countryOptions() {
        return texts(By.xpath(".//select[@id=//label[starts-with(normalize-space(.), 'Country')]/@for]/option"));
    }

    public Optional<String> nameError() {
        return fieldError(NAME);
    }

    public Optional<String> usernameError() {
        return fieldError(USERNAME);
    }

    public Optional<String> emailError() {
        return fieldError(EMAIL);
    }

    public Optional<String> passwordError() {
        return fieldError(PASSWORD);
    }

    public boolean isNameFocused() {
        return isFocused(NAME);
    }

    public Optional<String> banner() {
        return maybe(BANNER).map(Component::textOf);
    }

    @Step("Log in →")
    public void clickLogIn() {
        click(Aria.link("Log in →"));
    }

    @Step("Log in instead?")
    public void clickLogInInstead() {
        click(Aria.link("Log in instead?"));
    }
}
