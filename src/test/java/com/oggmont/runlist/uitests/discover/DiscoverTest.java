package com.oggmont.runlist.uitests.discover;

import static com.oggmont.runlist.uitests.support.wait.Eventually.eventually;
import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.pages.DiscoverPage;
import com.oggmont.runlist.uitests.pages.components.CardList;
import com.oggmont.runlist.uitests.pages.components.ReplaceDialog;
import com.oggmont.runlist.uitests.support.api.Api;
import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.junit.UiTest;
import com.oggmont.runlist.uitests.support.tags.Area;
import com.oggmont.runlist.uitests.support.tags.Empty;
import com.oggmont.runlist.uitests.support.tags.Failure;
import com.oggmont.runlist.uitests.support.tags.Happy;
import com.oggmont.runlist.uitests.support.tags.Intercept;
import com.oggmont.runlist.uitests.support.tags.Limit;
import com.oggmont.runlist.uitests.support.tags.Mock;
import com.oggmont.runlist.uitests.support.tags.NotFound;
import com.oggmont.runlist.uitests.support.tags.P1;
import com.oggmont.runlist.uitests.support.tags.P2;
import com.oggmont.runlist.uitests.support.tags.P3;
import com.oggmont.runlist.uitests.support.wait.Eventually;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Area.Disc
@DisplayName("UT-DISC-01 Discover playlists")
class DiscoverTest extends UiTest {

    private static final String RANDOM = "/api/v1/playlists/random";

    private DiscoverPage discover(TestUser me) {
        browser.signInAs(me, "/discover");
        DiscoverPage page = new DiscoverPage(browser);
        page.waitForHeading();
        return page;
    }

    /**
     * Favoriting changes a playlist's visibility and counts, so the cases that favorite a card get
     * their own public playlist (owned by a second fresh user) as the only "random" result, and
     * never touch the playlists other tests rely on. The favorite itself goes to the real API.
     */
    private Playlist onlyThisOnDiscover(TestUser owner, String name) {
        Playlist p = owner.playlist(name, data.catalog().t1());
        owner.favorite(p);
        Object item = owner.getPlaylist(p.id());
        String json = Api.JSON.writeValueAsString(Map.of("items", List.of(item), "limit", 12, "offset", 0, "total", 1));
        browser.network().mockJson(RANDOM, 200, json);
        return p;
    }

    @Test @Happy @P1
    @DisplayName("UT-DISC-01-H1 The grid")
    void theGrid() {
        DiscoverPage page = discover(fresh.user());
        eventually(() -> assertThat(page.intro()).isEqualTo("Public playlists from other people. Your favorites: 0 of 5"));
        eventually(() -> assertThat(page.cards().count()).isBetween(1, 12));
        assertThat(page.cards().cards()).allSatisfy(c -> assertThat(c.meta()).doesNotStartWith("by you"));
    }

    @Test @Happy @P2
    @DisplayName("UT-DISC-01-H2 Open a card")
    void openACard() {
        DiscoverPage page = discover(fresh.user());
        eventually(() -> assertThat(page.cards().count()).isPositive());
        page.cards().openFirst();
        browser.waitForPath(Pattern.compile("/playlists/\\d+"));
    }

    @Test @Happy @Mock @P3
    @DisplayName("UT-DISC-01-H3 Favorite from a card")
    void favoriteFromACard() {
        TestUser me = fresh.user();
        Playlist p = onlyThisOnDiscover(fresh.user("Diego Ramos"), "Pick " + run);
        DiscoverPage page = discover(me);
        CardList cards = page.cards();
        eventually(() -> assertThat(cards.has(p.name())).isTrue());
        cards.clickHeart(p.name());
        eventually(() -> assertThat(cards.card(p.name()).heartPressed()).isEqualTo("true"));
        eventually(() -> assertThat(page.toast().message()).isEqualTo("Added " + p.name() + " to favorites · 1 of 5"));
        assertThat(page.favoritesCount()).isEqualTo("1 of 5");
        assertThat(cards.has(p.name())).as("the card stays").isTrue();
    }

    @Test @Happy @P2
    @DisplayName("UT-DISC-01-H4 Shuffle")
    void shuffle() {
        DiscoverPage page = discover(fresh.user());
        eventually(() -> assertThat(page.cards().count()).isPositive());
        page.shuffle();
        eventually(() -> assertThat(page.cards().count()).isBetween(1, 12));
    }

    @Test @Happy @P3
    @DisplayName("UT-DISC-01-H5 Load more")
    void loadMore() {
        for (String helper : List.of("Helper One", "Helper Two", "Helper Three")) {
            fresh.user(helper).fiveFavorites();
        }
        DiscoverPage page = discover(fresh.user());
        eventually(() -> assertThat(page.cards().count()).isEqualTo(12));
        page.loadMore();
        eventually(() -> assertThat(page.cards().count()).isGreaterThan(12));
        List<String> hrefs = page.cards().cards().stream().map(CardList.Card::href).toList();
        assertThat(new HashSet<>(hrefs)).as("no card appears twice").hasSameSizeAs(hrefs);
    }

    @Test @Happy @P2
    @DisplayName("UT-DISC-01-H6 Excludes what I favorited")
    void excludesWhatIFavorited() {
        TestUser me = fresh.user();
        me.favorite(data.plPublic());
        DiscoverPage page = discover(me);
        for (int i = 0; i < 3; i++) {
            page.shuffle();
            eventually(() -> assertThat(page.isLoading()).isFalse());
            assertThat(page.cards().has("Shown " + run)).isFalse();
        }
    }

    @Test @Empty @Mock @P3
    @DisplayName("UT-DISC-01-E1 Nothing to discover")
    void nothingToDiscover() {
        browser.network().mockJson(RANDOM, 200, "{\"items\":[],\"limit\":12,\"offset\":0,\"total\":0}");
        DiscoverPage page = discover(fresh.user());
        eventually(() -> assertThat(page.states().emptyTitle()).isEqualTo("You've favorited everything we found"));
        assertThat(page.states().emptyText()).isEqualTo("Check back later for new playlists.");
    }

    @Test @NotFound @Mock @P3
    @DisplayName("UT-DISC-01-N1 Became private before the click")
    void becamePrivateBeforeTheClick() {
        TestUser me = fresh.user();
        TestUser owner = fresh.user("Diego Ramos");
        Playlist p = onlyThisOnDiscover(owner, "Fading " + run);
        DiscoverPage page = discover(me);
        eventually(() -> assertThat(page.cards().has(p.name())).isTrue());
        owner.unfavorite(p);
        page.cards().clickHeart(p.name());
        eventually(() -> assertThat(page.toast().message()).isEqualTo("That playlist is no longer public."));
        eventually(() -> assertThat(page.cards().has(p.name())).as("the card is gone").isFalse());
    }

    @Test @Limit @P3
    @DisplayName("UT-DISC-01-L1 At 5 favorites")
    void at5Favorites() {
        TestUser me = fresh.user();
        me.fiveFavorites();
        DiscoverPage page = discover(me);
        eventually(() -> assertThat(page.cards().count()).isPositive());
        page.cards().clickFirstHeart();
        eventually(() -> assertThat(new ReplaceDialog(browser).isOpen()).isTrue());
    }

    @Test @Failure @Intercept @P2
    @DisplayName("UT-DISC-01-R1 Fails")
    void fails() {
        DiscoverPage page = discover(fresh.user());
        browser.network().block("*/api/v1/playlists/random*");
        browser.reload();
        eventually(Eventually.FAILURE_STATE, () -> assertThat(page.states().errorMessage()).isEqualTo("Couldn't load playlists."));
        assertThat(page.states().hasTryAgain()).isTrue();
    }
}
