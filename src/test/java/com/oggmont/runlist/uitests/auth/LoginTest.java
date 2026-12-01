package com.oggmont.runlist.uitests.auth;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.LoginPage;
import com.oggmont.runlist.uitests.pages.SignupPage;
import com.oggmont.runlist.uitests.pages.SongsPage;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.Invalid;
import com.oggmont.runlist.uitests.support.tags.KnownIssue;
import com.oggmont.runlist.uitests.support.tags.Limit;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.ProdImage;
import com.oggmont.runlist.uitests.support.tags.Serial;
import com.oggmont.runlist.uitests.support.tags.Unauth;
import java.time.Duration;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Auth
@DisplayName("UT-AUTH-01 Log in")
class LoginTest extends UiTest {

    static final String WRONG = "That username and password don't match. Check them and try again.";
    static final Pattern GREETING_SOFIA = Pattern.compile("^Good (morning|afternoon|evening), Sofía$");

    @Test @Happy @P1
    @DisplayName("UT-AUTH-01-H1 Log in with the username")
    void logInWithTheUsername() {
        TestUser me = fresh.user();
        new LoginPage(browser).open().logIn(me.username(), me.password());
        browser.waitForPath("/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.greeting()).matches(GREETING_SOFIA));
        assertThat(home.header().hasAccountMenu()).isTrue();
    }

    @Test @Happy @P2
    @DisplayName("UT-AUTH-01-H2 Log in with the email")
    void logInWithTheEmail() {
        TestUser me = fresh.user();
        new LoginPage(browser).open().logIn(me.email(), me.password());
        browser.waitForPath("/");
        eventually(() -> assertThat(new HomePage(browser).header().hasAccountMenu()).isTrue());
    }

    @Test @Happy @P2
    @DisplayName("UT-AUTH-01-H3 Enter submits")
    void enterSubmits() {
        TestUser me = fresh.user();
        LoginPage login = new LoginPage(browser).open().fill(me.username(), me.password());
        login.pressEnterInPassword();
        browser.waitForPath("/");
    }

    @Test @Happy @P2
    @DisplayName("UT-AUTH-01-H4 Back to where you were going")
    void backToWhereYouWereGoing() {
        TestUser me = fresh.user();
        browser.open("/songs?q=come+together");
        browser.waitForPath("/login");
        new LoginPage(browser).logIn(me.username(), me.password());
        browser.waitForPath("/songs?q=come+together");
        SongsPage songs = new SongsPage(browser);
        eventually(() -> assertThat(songs.query()).isEqualTo("come together"));
    }

    @Test @Happy @P2
    @DisplayName("UT-AUTH-01-H5 Show and hide the password")
    void showAndHideThePassword() {
        LoginPage login = new LoginPage(browser).open();
        login.typePassword(config.password());
        login.showPassword();
        eventually(() -> assertThat(login.passwordType()).isEqualTo("text"));
        login.hidePassword();
        eventually(() -> assertThat(login.passwordType()).isEqualTo("password"));
    }

    @Test @Happy @P2
    @DisplayName("UT-AUTH-01-H6 Link to sign up")
    void linkToSignUp() {
        new LoginPage(browser).open().clickSignUp();
        browser.waitForPath("/signup");
        eventually(() -> assertThat(new SignupPage(browser).heading()).isEqualTo("Create your account"));
    }

    @Test @Invalid @P2
    @DisplayName("UT-AUTH-01-I1 Wrong password")
    void wrongPassword() {
        TestUser me = fresh.user();
        LoginPage login = new LoginPage(browser).open();
        login.logIn(me.username(), "wrong-" + run);
        eventually(() -> assertThat(login.banner()).hasValue(WRONG));
        assertThat(browser.path()).isEqualTo("/login");
        eventually(() -> assertThat(login.submitText()).isEqualTo("Log in"));
        login.typeUsername("x");
        assertThat(login.username()).as("the fields are editable again").isEqualTo(me.username() + "x");
    }

    @Test @Invalid @P2
    @DisplayName("UT-AUTH-01-I2 Unknown user")
    void unknownUser() {
        LoginPage login = new LoginPage(browser).open();
        login.logIn(data.missingUsername(), config.password());
        eventually(() -> assertThat(login.banner()).hasValue(WRONG));
    }

    @Test @Invalid @P3
    @DisplayName("UT-AUTH-01-I3 Username field doesn't auto-capitalize")
    void usernameFieldDoesntAutoCapitalize() {
        LoginPage login = new LoginPage(browser).open();
        assertThat(login.usernameAttribute("autocapitalize")).isEqualTo("none");
        assertThat(login.usernameAttribute("autocorrect")).isEqualTo("off");
        assertThat(login.usernameAttribute("spellcheck")).isEqualTo("false");
    }

    @Test @Empty @P2 @KnownIssue("F-01")
    @DisplayName("UT-AUTH-01-E1 Both empty")
    void bothEmpty() {
        LoginPage login = new LoginPage(browser).open();
        login.submit();
        eventually(() -> assertThat(login.usernameError()).hasValue("Enter your username or email."));
        assertThat(login.passwordError()).hasValue("Enter your password.");
        assertThat(login.banner()).isEmpty();
        eventually(Duration.ofSeconds(3), () -> assertThat(login.isUsernameFocused())
                .as("focus is on Username or email").isTrue());
    }

    @Test @Empty @P2
    @DisplayName("UT-AUTH-01-E2 Username only spaces")
    void usernameOnlySpaces() {
        LoginPage login = new LoginPage(browser).open();
        login.fill("   ", config.password()).submit();
        eventually(() -> assertThat(login.usernameError()).hasValue("Enter your username or email."));
    }

    @Test @Empty @P2
    @DisplayName("UT-AUTH-01-E3 Password empty")
    void passwordEmpty() {
        LoginPage login = new LoginPage(browser).open();
        login.fill("t" + run + ".someone", null).submit();
        eventually(() -> assertThat(login.passwordError()).hasValue("Enter your password."));
        assertThat(login.usernameError()).isEmpty();
    }

    @Test @Unauth @P2
    @DisplayName("UT-AUTH-01-U1 Already signed in")
    void alreadySignedIn() {
        browser.signInAs(fresh.user(), "/login");
        browser.waitForPath("/");
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-AUTH-01-R1 API unreachable")
    void apiUnreachable() {
        TestUser me = fresh.user();
        LoginPage login = new LoginPage(browser).open();
        browser.network().block("*/api/v1/auth/login*");
        login.logIn(me.username(), me.password());
        eventually(() -> assertThat(login.banner()).hasValueSatisfying(b -> assertThat(b).contains("Can't reach Runlist right now.")));
        assertThat(login.hasTryAgain()).isTrue();
        browser.network().unblock();
        login.tryAgain();
        browser.waitForPath("/");
    }

    @Test @Limit @ProdImage @Serial @P3
    @DisplayName("UT-AUTH-01-L1 Rate limit")
    void rateLimit() throws InterruptedException {
        TestUser me = fresh.user();
        browser.openUrl(config.prodImageUrl() + "/login");
        LoginPage login = new LoginPage(browser);
        String text = "";
        for (int i = 0; i < 21 && !text.contains("429"); i++) {
            login.logIn(me.username(), "wrong-" + run);
            eventually(() -> assertThat(login.banner()).isPresent());
            eventually(() -> assertThat(login.submitText()).isEqualTo("Log in"));
            text = login.banner().orElse("");
        }
        assertThat(text).doesNotContain(WRONG);
        // Today's text (Q-UT-01): nginx answers 429 with HTML.
        assertThat(text).contains("Request failed with status 429");
        // nginx blocks this IP for a minute: the other prodimage cases (same lock) wait for it.
        Thread.sleep(Duration.ofSeconds(61));
    }
}
