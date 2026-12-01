package com.oggmont.runlist.uitests.pages;

import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import java.util.Optional;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;

/** S1 Login: {@code Username or email}, {@code Password} (with Show/Hide), {@code Log in}, the banner. */
public final class LoginPage extends Page {

    private static final By FORM = Aria.role("form", "Log in");
    private static final By USERNAME = Aria.field("Username or email");
    private static final By PASSWORD = Aria.field("Password");
    private static final By SUBMIT = By.xpath("//form[@aria-label='Log in']//button[@type='submit'][not(normalize-space(.)='Try again')]");
    private static final By BANNER = By.xpath("//form[@aria-label='Log in']//*[@role='alert']");

    public LoginPage(Browser browser) {
        super(browser);
    }

    @Step("Open Login")
    public LoginPage open() {
        browser.open("/login");
        waitFor(USERNAME);
        return this;
    }

    public boolean isShown() {
        return isPresent(FORM);
    }

    @Step("Fill the login form: {username}")
    public LoginPage fill(String username, String password) {
        if (username != null) {
            type(USERNAME, username);
        }
        if (password != null) {
            type(PASSWORD, password);
        }
        return this;
    }

    @Step("Log in as {username}")
    public void logIn(String username, String password) {
        fill(username, password);
        submit();
    }

    @Step("Log in")
    public void submit() {
        click(SUBMIT);
    }

    @Step("Press Enter in Password")
    public void pressEnterInPassword() {
        press(PASSWORD, Keys.ENTER);
    }

    public void typeUsername(String text) {
        append(USERNAME, text);
    }

    public void typePassword(String text) {
        type(PASSWORD, text);
    }

    public String username() {
        return value(USERNAME);
    }

    public String usernameAttribute(String name) {
        return attribute(USERNAME, name);
    }

    public String passwordType() {
        return attribute(PASSWORD, "type");
    }

    public String submitText() {
        return text(SUBMIT);
    }

    public Optional<String> banner() {
        return maybe(BANNER).map(Component::textOf);
    }

    public boolean hasTryAgain() {
        return isPresent(By.xpath("//form[@aria-label='Log in']//button" + Aria.named("Try again")));
    }

    @Step("Try again")
    public void tryAgain() {
        click(By.xpath("//form[@aria-label='Log in']//button" + Aria.named("Try again")));
    }

    @Step("Show password")
    public void showPassword() {
        click(Aria.button("Show password"));
    }

    @Step("Hide password")
    public void hidePassword() {
        click(Aria.button("Hide password"));
    }

    @Step("Create an account →")
    public void clickSignUp() {
        click(Aria.link("Create an account →"));
    }

    public Optional<String> usernameError() {
        return fieldError(USERNAME);
    }

    public Optional<String> passwordError() {
        return fieldError(PASSWORD);
    }

    public boolean isUsernameFocused() {
        return isFocused(USERNAME);
    }

    public String usernameInvalid() {
        return attribute(USERNAME, "aria-invalid");
    }

    public String passwordInvalid() {
        return attribute(PASSWORD, "aria-invalid");
    }

    /** The texts of the elements the field's {@code aria-describedby} names. */
    public java.util.List<String> describedBy(String label) {
        return describedTexts(label.equals("Password") ? PASSWORD : USERNAME);
    }
}
