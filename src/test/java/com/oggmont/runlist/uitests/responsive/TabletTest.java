package com.oggmont.runlist.uitests.responsive;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.DiscoverPage;
import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.components.Header;
import com.oggmont.runlist.uitests.pages.components.TabBar;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.tags.Tablet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Rectangle;

@Area.Resp
@DisplayName("UT-RESP-02 Tablet")
class TabletTest extends UiTest {

    @Test @Happy @P1 @Tablet
    @DisplayName("UT-RESP-02-H1 Top bar, no tab bar")
    void topBarNoTabBar() {
        browser.signInAs(fresh.user(), "/");
        new HomePage(browser).waitForHeading();
        eventually(() -> assertThat(new Header(browser).isNavShown()).isTrue());
        assertThat(new TabBar(browser).isShown()).isFalse();
    }

    @Test @Happy @P2 @Tablet
    @DisplayName("UT-RESP-02-H2 Three columns")
    void threeColumns() {
        fresh.user("Diego Ramos").fiveFavorites(); // at least 4 public playlists by someone else
        browser.signInAs(fresh.user(), "/discover");
        DiscoverPage page = new DiscoverPage(browser);
        eventually(() -> assertThat(page.cards().count()).isGreaterThanOrEqualTo(4));
        List<Rectangle> boxes = page.cards().boxes();
        int firstTop = boxes.get(0).getY();
        Set<Integer> lefts = boxes.stream().filter(b -> Math.abs(b.getY() - firstTop) < 2).map(Rectangle::getX).collect(Collectors.toSet());
        assertThat(lefts).as("the first row has 3 distinct x positions").hasSize(3);
    }

    @Test @Happy @P3 @Tablet
    @DisplayName("UT-RESP-02-H3 Compact header")
    void compactHeader() {
        browser.signInAs(fresh.user(), "/");
        Header header = new Header(browser);
        eventually(() -> assertThat(header.isNavShown()).isTrue());
        assertThat(header.isNavIconShown("Songs")).as("nav links show no icons").isFalse();
        assertThat(header.isNewPlaylistShown()).as("its accessible name is still New playlist").isTrue();
        assertThat(header.newPlaylistWidth()).as("New playlist is a +").isLessThan(64);
    }
}
