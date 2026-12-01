package com.oggmont.runlist.uitests.home;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Home
@DisplayName("UT-HOME-01 Greeting and sections")
class GreetingTest extends UiTest {

    @Test @Happy @P1
    @DisplayName("UT-HOME-01-H1 Everything is there")
    void everythingIsThere() {
        browser.signInAs(fresh.user(), "/");
        HomePage home = new HomePage(browser);
        // By the browser's local hour: before 12, before 18, after.
        String expected = (String) browser.script("""
                const h = new Date().getHours();
                return h < 12 ? 'Good morning' : h < 18 ? 'Good afternoon' : 'Good evening';""");
        eventually(() -> assertThat(home.greeting()).isEqualTo(expected + ", Sofía"));
        assertThat(home.sectionHeadings())
                .containsExactly("Your favorites", "Songs for you", "Playlists to discover", "Your other playlists");
    }
}
