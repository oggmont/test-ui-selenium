package com.oggmont.runlist.uitests.signup;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.ProfilePage;
import com.oggmont.runlist.uitests.pages.SignupPage;
import com.oggmont.runlist.uitests.pages.SignupPage.Values;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.Invalid;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.Unauth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Sign
@DisplayName("UT-SIGN-01 Sign up")
class SignUpTest extends UiTest {

    /** Valid values with a new username {@code t{run}.s<n>} (deleted after the test if it gets created). */
    private Values valid() {
        String username = fresh.signUpUsername();
        return new Values("Sofía López", username, username + "@example.com", config.password(), null);
    }

    @Test @Happy @P1
    @DisplayName("UT-SIGN-01-H1 Sign up with every field")
    void signUpWithEveryField() {
        Values values = valid().withCountry("Mexico");
        new SignupPage(browser).open().fill(values).submit();
        browser.waitForPath("/");
        eventually(() -> assertThat(new HomePage(browser).greeting()).matches("^Good (morning|afternoon|evening), Sofía$"));
        ProfilePage profile = new ProfilePage(browser).open(values.username());
        eventually(() -> assertThat(profile.handle()).isEqualTo("@" + values.username() + " · Mexico"));
    }

    @Test @Happy @P2
    @DisplayName("UT-SIGN-01-H2 Country is optional")
    void countryIsOptional() {
        new SignupPage(browser).open().fill(valid()).submit();
        browser.waitForPath("/");
    }

    @Test @Happy @P2
    @DisplayName("UT-SIGN-01-H3 Username suggested from the name")
    void usernameSuggestedFromTheName() {
        SignupPage page = new SignupPage(browser).open();
        page.typeName("Sofía López");
        eventually(() -> assertThat(page.username()).isEqualTo("sofia.lopez"));
    }

    @Test @Happy @P2
    @DisplayName("UT-SIGN-01-H4 An edited username stays")
    void anEditedUsernameStays() {
        SignupPage page = new SignupPage(browser).open();
        page.typeName("Ana");
        page.typeUsername("mine" + run);
        page.typeName(" García");
        assertThat(page.username()).isEqualTo("mine" + run);
    }

    @Test @Happy @P2
    @DisplayName("UT-SIGN-01-H5 Countries load")
    void countriesLoad() {
        SignupPage page = new SignupPage(browser).open();
        eventually(() -> assertThat(page.countryOptions()).hasSizeGreaterThan(100));
        assertThat(page.countryOptions().get(0)).isEqualTo("Choose a country");
        assertThat(page.countryOptions()).contains("Mexico");
    }

    @Test @Happy @P2
    @DisplayName("UT-SIGN-01-H6 Link to log in")
    void linkToLogIn() {
        new SignupPage(browser).open().clickLogIn();
        browser.waitForPath("/login");
    }

    @Test @Invalid @P2
    @DisplayName("UT-SIGN-01-I1 Username format, on blur")
    void usernameFormatOnBlur() {
        SignupPage page = new SignupPage(browser).open();
        page.typeUsername("Ab");
        page.tab();
        eventually(() -> assertThat(page.usernameError()).hasValue("Use 3–30 characters: a–z, 0–9, dots and underscores."));
        assertThat(page.usernameInvalid()).isEqualTo("true");
    }

    @Test @Invalid @P2
    @DisplayName("UT-SIGN-01-I2 Username can't exceed 30")
    void usernameCantExceed30() {
        SignupPage page = new SignupPage(browser).open();
        page.typeUsername("a".repeat(35));
        assertThat(page.username()).isEqualTo("a".repeat(30));
    }

    @Test @Invalid @P2
    @DisplayName("UT-SIGN-01-I3 Email format, on blur")
    void emailFormatOnBlur() {
        SignupPage page = new SignupPage(browser).open();
        page.typeEmail("sofia@");
        page.tab();
        eventually(() -> assertThat(page.emailError()).hasValue("Enter an email address like name@example.com."));
    }

    @Test @Invalid @P2
    @DisplayName("UT-SIGN-01-I4 Short password, on blur")
    void shortPasswordOnBlur() {
        SignupPage page = new SignupPage(browser).open();
        page.typePassword("short");
        page.tab();
        eventually(() -> assertThat(page.passwordError()).hasValue("Use at least 8 characters."));
    }

    @Test @Invalid @P2
    @DisplayName("UT-SIGN-01-I5 Long password, on blur")
    void longPasswordOnBlur() {
        SignupPage page = new SignupPage(browser).open();
        page.typePassword("p".repeat(73));
        page.tab();
        eventually(() -> assertThat(page.passwordError()).hasValue("Use at most 72 characters."));
    }

    @Test @Invalid @P2
    @DisplayName("UT-SIGN-01-I6 Username taken")
    void usernameTaken() {
        String taken = data.owner().username();
        SignupPage page = new SignupPage(browser).open();
        page.fill(valid().withUsername(taken)).submit();
        eventually(() -> assertThat(page.usernameError()).hasValue("That username is taken. Try " + taken + "2."));
        assertThat(browser.path()).isEqualTo("/signup");
    }

    @Test @Invalid @P2
    @DisplayName("UT-SIGN-01-I7 Email taken")
    void emailTaken() {
        SignupPage page = new SignupPage(browser).open();
        page.fill(valid().withEmail(data.owner().email())).submit();
        eventually(() -> assertThat(page.emailError()).hasValue("An account with this email exists. Log in instead?"));
        page.clickLogInInstead();
        browser.waitForPath("/login");
    }

    @Test @Invalid @P2
    @DisplayName("UT-SIGN-01-I8 Markup in the name")
    void markupInTheName() {
        new SignupPage(browser).open().fill(valid().withName("<b>Bold</b> " + run)).submit();
        browser.waitForPath("/");
        HomePage home = new HomePage(browser);
        eventually(() -> assertThat(home.greeting()).as("the greeting shows the markup as text").endsWith(", <b>Bold</b>"));
        assertThat(browser.alertOpen()).as("no script ran").isFalse();
    }

    @Test @Empty @P2
    @DisplayName("UT-SIGN-01-E1 Submit an empty form")
    void submitAnEmptyForm() {
        SignupPage page = new SignupPage(browser).open();
        page.submit();
        eventually(() -> assertThat(page.nameError()).hasValue("Enter your name."));
        assertThat(page.usernameError()).isPresent();
        assertThat(page.emailError()).isPresent();
        assertThat(page.passwordError()).isPresent();
        eventually(() -> assertThat(page.isNameFocused()).as("focus on Name").isTrue());
    }

    @Test @Empty @P2
    @DisplayName("UT-SIGN-01-E2 Name only spaces")
    void nameOnlySpaces() {
        SignupPage page = new SignupPage(browser).open();
        page.typeName("   ");
        page.tab();
        eventually(() -> assertThat(page.nameError()).hasValue("Enter your name."));
    }

    @Test @Unauth @P2
    @DisplayName("UT-SIGN-01-U1 Already signed in")
    void alreadySignedIn() {
        browser.signInAs(fresh.user(), "/signup");
        browser.waitForPath("/");
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-SIGN-01-R1 API unreachable on submit")
    void apiUnreachableOnSubmit() {
        Values values = valid();
        SignupPage page = new SignupPage(browser).open().fill(values);
        browser.network().block("*/api/v1/users");
        page.submit();
        eventually(() -> assertThat(page.banner()).hasValue("Can't reach the server. Check your connection."));
        assertThat(page.username()).isEqualTo(values.username());
        assertThat(page.email()).isEqualTo(values.email());
    }

    @Test @Failure @Intercept @P3
    @DisplayName("UT-SIGN-01-R2 Countries don't load")
    void countriesDontLoad() {
        browser.open("/login"); // the app's origin, so the block applies before Sign up loads
        browser.network().block("*/api/v1/reference/countries*");
        SignupPage page = new SignupPage(browser).open().fill(valid());
        eventually(() -> assertThat(page.countryOptions()).containsExactly("Choose a country"));
        page.submit();
        browser.waitForPath("/");
    }

}
