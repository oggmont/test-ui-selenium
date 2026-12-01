package com.oggmont.runlist.uitests.favorites;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.DiscoverPage;
import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.pages.PlaylistPage;
import com.oggmont.runlist.uitests.pages.components.ReplaceDialog;
import com.oggmont.runlist.uitests.support.api.Api;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.browser.CountsRequests;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Limit;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Fav
@DisplayName("UT-FAV-06 Replace a favorite")
class ReplaceFavoriteTest extends UiTest {

    private TestUser me;
    private Playlist f;
    private PlaylistPage page;

    private List<String> letters(String... ls) {
        return java.util.Arrays.stream(ls).map(l -> l + " " + run).toList();
    }

    /** fresh at 5 of 5 (own A … E) and a sixth own playlist F. */
    private void atFive() {
        me = fresh.user();
        me.fiveFavorites();
        f = me.playlist("F " + run);
    }

    private ReplaceDialog openOnF() {
        browser.signInAs(me, f.path());
        page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo("F " + run));
        page.clickFavorite();
        ReplaceDialog dialog = new ReplaceDialog(browser);
        eventually(() -> assertThat(dialog.isOpen()).isTrue());
        return dialog;
    }

    @Test @Happy @P1
    @DisplayName("UT-FAV-06-H1 The dialog")
    void theDialog() {
        atFive();
        ReplaceDialog dialog = openOnF();
        eventually(() -> assertThat(dialog.radioCount()).isEqualTo(5));
        assertThat(dialog.text()).contains("You can have 5. Pick one to replace with F " + run + ".");
        assertThat(dialog.hasRadioGroup()).isTrue();
        assertThat(dialog.options()).extracting(ReplaceDialog.Option::name).containsExactlyElementsOf(letters("A", "B", "C", "D", "E"));
        assertThat(dialog.options()).allSatisfy(o -> assertThat(o.meta()).isEqualTo("by you · becomes private"));
        assertThat(dialog.isReplaceDisabled()).isTrue();
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-06-H2 Replace")
    void replace() {
        atFive();
        ReplaceDialog dialog = openOnF();
        dialog.pick("A " + run);
        dialog.replace();
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Replaced A " + run + " with F " + run + " · A " + run + " is now private"));
        eventually(() -> assertThat(page.favoriteText()).isEqualTo("Favorited"));
        HomePage home = new HomePage(browser).open();
        eventually(() -> assertThat(home.favorites().names()).containsExactlyElementsOf(letters("B", "C", "D", "E", "F")));
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-06-H3 What each row says")
    void whatEachRowSays() {
        me = fresh.user();
        TestUser fresh2 = fresh.user("Diego Ramos");
        List<Playlist> own = new ArrayList<>();
        for (String l : List.of("A", "B", "C", "D")) {
            Playlist p = me.playlist(l + " " + run);
            me.favorite(p);
            own.add(p);
        }
        fresh2.favorite(own.get(1));
        // Z: fresh2's, and only fresh keeps it (as in UT-FAV-05).
        Playlist z = fresh2.playlist("Z " + run);
        fresh2.favorite(z);
        me.favorite(z);
        fresh2.unfavorite(z);
        f = me.playlist("F " + run);
        ReplaceDialog dialog = openOnF();
        eventually(() -> assertThat(dialog.meta("B " + run)).isEqualTo("by you · stays public · 1 other has it"));
        assertThat(dialog.meta("Z " + run)).isEqualTo("by Diego Ramos · becomes private · you can't open it again");
    }

    @Test @Happy @P2
    @DisplayName("UT-FAV-06-H4 From a Discover card")
    void fromADiscoverCard() {
        atFive();
        browser.signInAs(me, "/discover");
        DiscoverPage discover = new DiscoverPage(browser);
        eventually(() -> assertThat(discover.cards().count()).isPositive());
        String name = discover.cards().clickFirstHeart();
        ReplaceDialog dialog = new ReplaceDialog(browser);
        eventually(() -> assertThat(dialog.text()).contains("Pick one to replace with " + name + "."));
    }

    private void closesWithoutChange(Consumer<ReplaceDialog> close) {
        atFive();
        ReplaceDialog dialog = openOnF();
        browser.network().sentRequests(); // count from here
        close.accept(dialog);
        eventually(() -> assertThat(dialog.isOpen()).isFalse());
        assertThat(page.favoriteText()).isEqualTo("Favorite");
        assertThat(browser.network().sentRequests())
                .filteredOn(r -> r.matches("^(PUT|DELETE) .*/api/v1/me/following/playlists/.*"))
                .as("no request made").isEmpty();
        var items = me.call("GET", "/me/following/playlists", Api.Request.with().query(Map.of("sort", "name"))).body().path("items");
        List<String> names = new ArrayList<>();
        items.forEach(i -> names.add(i.path("playlist").path("name").asString()));
        assertThat(names).as("5 favorites unchanged").containsExactlyElementsOf(letters("A", "B", "C", "D", "E"));
    }

    @Test @Empty @P2
    @DisplayName("UT-FAV-06-E1 Cancel")
    @CountsRequests
    void cancel() {
        closesWithoutChange(ReplaceDialog::cancel);
    }

    @Test @Empty @P2
    @DisplayName("UT-FAV-06-E2 Esc")
    @CountsRequests
    void esc() {
        closesWithoutChange(d -> d.pressKey(org.openqa.selenium.Keys.ESCAPE));
    }

    @Test @Limit @P3
    @DisplayName("UT-FAV-06-L1 Fifth made elsewhere")
    void fifthMadeElsewhere() {
        me = fresh.user();
        for (String l : List.of("A", "B", "C", "D")) {
            me.favorite(me.playlist(l + " " + run));
        }
        Playlist fifth = me.playlist("E " + run);
        f = me.playlist("F " + run);
        browser.signInAs(me, f.path());
        page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.heading()).isEqualTo("F " + run));
        me.favorite(fifth);
        page.clickFavorite();
        eventually(() -> assertThat(new ReplaceDialog(browser).isOpen()).as("from the API: favorite_limit_reached").isTrue());
    }
}
