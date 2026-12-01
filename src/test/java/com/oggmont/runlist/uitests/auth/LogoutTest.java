package com.oggmont.runlist.uitests.auth;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.ProfilePage;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.Phone;
import com.oggmont.runlist.uitests.support.tags.Unauth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Auth
@DisplayName("UT-AUTH-02 Log out")
class LogoutTest extends UiTest {

    private Header signedInOnHome(TestUser me) {
        browser.signInAs(me, "/");
        Header header = new Header(browser);
        eventually(() -> assertThat(header.hasAccountMenu()).isTrue());
        return header;
    }

    @Test @Happy @P1
    @DisplayName("UT-AUTH-02-H1 Log out from the account menu")
    void logOutFromTheAccountMenu() {
        signedInOnHome(fresh.user()).logOut();
        browser.waitForPath("/login");
        assertThat(browser.sessionItem(Browser.REFRESH_KEY)).isNull();
    }

    @Test @Happy @P2
    @DisplayName("UT-AUTH-02-H2 The account menu says who you are")
    void theAccountMenuSaysWhoYouAre() {
        TestUser me = fresh.user();
        Header header = signedInOnHome(me);
        header.openAccountMenu();
        assertThat(header.accountMenuLabel()).contains("Sofía López").contains("@" + me.username());
    }

    @Test @Happy @P2
    @DisplayName("UT-AUTH-02-H3 Back after logging out")
    void backAfterLoggingOut() {
        browser.open("/login"); // a person arrives from somewhere: Back must not leave the app
        Header header = signedInOnHome(fresh.user());
        header.logOut();
        browser.waitForPath("/login");
        browser.back();
        browser.waitForPath("/login");
        assertThat(header.hasAccountMenu()).isFalse();
    }

    @Test @Happy @P2 @Phone
    @DisplayName("UT-AUTH-02-H4 Log out on a phone")
    void logOutOnAPhone() {
        browser.signInAs(fresh.user(), "/");
        HomePage home = new HomePage(browser);
        home.tabBar().clickTab("Me");
        new ProfilePage(browser).logOut();
        browser.waitForPath("/login");
    }

    @Test @Unauth @P2
    @DisplayName("UT-AUTH-02-U1 The old session can't be used")
    void theOldSessionCantBeUsed() {
        Header header = signedInOnHome(fresh.user());
        String kept = browser.sessionItem(Browser.REFRESH_KEY);
        header.logOut();
        browser.waitForPath("/login");
        browser.setSessionItem(Browser.REFRESH_KEY, kept);
        browser.open("/");
        browser.waitForPath("/login");
    }
}
