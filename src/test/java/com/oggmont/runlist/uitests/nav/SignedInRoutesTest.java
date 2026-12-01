package com.oggmont.runlist.uitests.nav;

import com.oggmont.runlist.uitests.pages.LoginPage;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.Unauth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Area.Nav
@DisplayName("UT-NAV-02 Signed-in routes when signed out")
class SignedInRoutesTest extends UiTest {

    @ParameterizedTest(name = "UT-NAV-02-H1 Back to the route after login [{0}]")
    @ValueSource(strings = {"/", "/songs", "/discover", "/me"})
    @Happy @P1
    @DisplayName("UT-NAV-02-H1 Back to the route after login")
    void backToTheRouteAfterLogin(String route) {
        TestUser me = fresh.user();
        browser.open(route);
        browser.waitForPath("/login");
        new LoginPage(browser).logIn(me.username(), me.password());
        browser.waitForPath(route.equals("/me") ? "/u/" + me.username() : route);
    }

    @ParameterizedTest(name = "UT-NAV-02-U1 Redirect to Login [{0}]")
    @ValueSource(strings = {"/", "/songs", "/discover", "/me"})
    @Unauth @P2
    @DisplayName("UT-NAV-02-U1 Redirect to Login")
    void redirectToLogin(String route) {
        browser.open(route);
        browser.waitForPath("/login");
    }
}
