package com.oggmont.runlist.uitests.cross;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.a11y.Screens;
import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.LoginPage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.ProfilePage;
import com.oggmont.runlist.uitests.pages.components.AddMenu;
import com.oggmont.runlist.uitests.pages.components.Toast;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Invalid;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.ProdImage;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.logging.Level;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@Area.X
@DisplayName("UT-X Cross-cutting tests")
class CrossCuttingTest extends UiTest {

    @ParameterizedTest(name = "UT-X-01 No console errors [{0}]")
    @EnumSource(value = Screens.class, mode = EnumSource.Mode.EXCLUDE, names = {"LOGIN", "SIGNUP"})
    @Happy @P2
    @DisplayName("UT-X-01 No console errors")
    void noConsoleErrors(Screens screen) {
        screen.open(browser, data, fresh);
        List<String> severe = browser.consoleEntries().stream()
                .filter(e -> e.getLevel().intValue() >= Level.SEVERE.intValue())
                .map(e -> e.getMessage()).toList();
        assertThat(severe).as("console errors on " + screen).isEmpty();
    }

    @Test @Happy @ProdImage @P3
    @DisplayName("UT-X-02 Reload on any route")
    void reloadOnAnyRoute() {
        TestUser me = fresh.user();
        browser.signInAs(me, config.prodImageUrl(), "/");
        HomePage page = new HomePage(browser);
        for (String path : List.of("/songs?q=abc", "/discover", data.plPublic().path(), "/u/" + me.username())) {
            browser.openUrl(config.prodImageUrl() + path);
            browser.reload();
            eventually(() -> assertThat(page.hasHeading()).as(path + " renders after a reload").isTrue());
            assertThat(browser.pageSource()).doesNotContain("404 Not Found");
        }
    }

    @Test @Invalid @P2
    @DisplayName("UT-X-03 Markup never runs")
    void markupNeverRuns() {
        String name = "<img src=x onerror=alert(1)> " + run;
        String description = "<script>alert(2)</script>";
        TestUser me = fresh.user();
        Playlist p = me.playlist(name, List.of(), description);
        me.favorite(p);
        browser.signInAs(me, p.path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo(name));
        assertThat(page.description()).hasValue(description);
        HomePage home = new HomePage(browser).open();
        eventually(() -> assertThat(home.favorites().has(name)).isTrue());
        eventually(() -> assertThat(home.songs().rowCount()).isEqualTo(6));
        home.songs().clickAddAt(0);
        AddMenu menu = new AddMenu(browser);
        eventually(() -> assertThat(menu.names()).contains(name));
        menu.pressEscape();
        ProfilePage profile = new ProfilePage(browser).open(me.username());
        eventually(() -> assertThat(profile.favorites().has(name)).isTrue());
        assertThat(profile.hasInjectedImage()).as("no markup was rendered").isFalse();
        assertThat(browser.alertOpen()).as("no alert ran").isFalse();
    }

    @Test @Happy @P2
    @DisplayName("UT-X-04 Toast timing")
    void toastTiming() {
        TestUser me = fresh.user();
        Playlist p = me.playlist("Timing " + run);
        browser.signInAs(me, p.path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo("Timing " + run));
        Toast toast = page.toast();
        page.clickFavorite();
        eventually(() -> assertThat(toast.isShown()).isTrue());
        Instant shown = Instant.now();
        Eventually.eventually(Duration.ofSeconds(10), () -> assertThat(toast.isShown()).isFalse());
        long lasted = Duration.between(shown, Instant.now()).toMillis();
        assertThat(lasted).as("the toast lasted " + lasted + " ms").isBetween(4_000L, 6_500L);
        // Hovered, it stays.
        page.clickFavorite();
        eventually(() -> assertThat(toast.isShown()).isTrue());
        toast.hover();
        Eventually.stays(Duration.ofSeconds(7), () -> assertThat(toast.isShown()).as("stays while the pointer is over it").isTrue());
    }

    @Test @Happy @P2
    @DisplayName("UT-X-05 Cold start")
    void coldStart() {
        Instant started = Instant.now();
        LoginPage login = new LoginPage(browser);
        browser.open("/login");
        Eventually.eventually(Duration.ofSeconds(30), () -> assertThat(login.heading()).isEqualTo("Log in"));
        assertThat(Duration.between(started, Instant.now())).isLessThan(Duration.ofSeconds(30));
    }

    @Test @Happy @ProdImage @P3
    @DisplayName("UT-X-06 Security headers")
    void securityHeaders() throws Exception {
        HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        HttpResponse<String> root = http.send(HttpRequest.newBuilder(URI.create(config.prodImageUrl() + "/")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(root.headers().firstValue("x-frame-options")).hasValue("DENY");
        assertThat(root.headers().firstValue("x-content-type-options")).hasValue("nosniff");
        assertThat(root.headers().firstValue("referrer-policy")).hasValue("strict-origin-when-cross-origin");
        HttpResponse<String> health = http.send(HttpRequest.newBuilder(URI.create(config.prodImageUrl() + "/healthz")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(health.statusCode()).isEqualTo(200);
        assertThat(health.body().strip()).isEqualTo("ok");
    }
}
