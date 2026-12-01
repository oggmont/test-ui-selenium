package com.oggmont.runlist.uitests.a11y;

import com.oggmont.runlist.uitests.pages.HomePage;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.data.Fresh;
import com.oggmont.runlist.uitests.support.data.RunData;
import java.util.function.Function;

/**
 * The screens of UT-A11Y-01-H1 (and UT-X-01), each with who looks at it. Opening one waits until
 * its heading shows and its sections finished loading.
 */
public enum Screens {
    LOGIN("/login", Who.ANON, d -> "/login"),
    SIGNUP("/signup", Who.ANON, d -> "/signup"),
    HOME("/", Who.FRESH, d -> "/"),
    SONGS("/songs", Who.FRESH, d -> "/songs"),
    SEARCH("/songs?q=come+together", Who.FRESH, d -> "/songs?q=come+together"),
    DISCOVER("/discover", Who.FRESH, d -> "/discover"),
    PLAYLIST_OWNER("/playlists/{pl_public} (owner)", Who.OWNER, d -> d.plPublic().path()),
    PLAYLIST_VISITOR("/playlists/{pl_public} (visitor)", Who.FRESH, d -> d.plPublic().path()),
    PROFILE("/u/{me}", Who.FRESH, d -> null);

    enum Who { ANON, FRESH, OWNER }

    private final String label;
    private final Who who;
    private final Function<RunData, String> path;

    Screens(String label, Who who, Function<RunData, String> path) {
        this.label = label;
        this.who = who;
        this.path = path;
    }

    public boolean signedIn() {
        return who != Who.ANON;
    }

    @Override
    public String toString() {
        return label;
    }

    /** Opens the screen as its viewer and waits until it has settled. */
    public void open(Browser browser, RunData data, Fresh fresh) {
        if (who == Who.ANON) {
            browser.open(path.apply(data));
        } else {
            TestUser me = who == Who.OWNER ? data.owner() : fresh.user();
            String target = this == PROFILE ? "/u/" + me.username() : path.apply(data);
            browser.signInAs(me, target);
        }
        HomePage page = new HomePage(browser); // any screen: only its heading and loading state are read
        page.waitForHeading();
        browser.waitUntil(d -> !page.isLoading());
    }
}
