package com.oggmont.runlist.uitests.support.data;

import com.oggmont.runlist.uitests.support.api.Playlist;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.config.TestConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The run's shared, read-only test data (UI-Test-Design.md §5.2): the catalog, the fixture users
 * and their playlists. Built once per run by {@link com.oggmont.runlist.uitests.support.junit.UiTestExtension}
 * and closed (every fixture user deleted, cascading to their playlists) after the last test.
 *
 * <p>Tests never change this data. A case that writes gets its own {@link Fresh} users.
 */
public final class RunData implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(RunData.class);

    private final String run;
    private final Catalog catalog;
    private final TestUser owner;
    private final TestUser fan;
    private final TestUser stranger;
    private final TestUser editor;
    private final TestUser viewer;
    private final Playlist plPrivate;
    private final Playlist plPublic;
    private final Playlist plFanned;
    private final Playlist plEmpty;
    private final Playlist plShared;
    private final List<TestUser> created;
    /** Numbers the fresh users of the whole run: {@code t{run}.f1}, {@code t{run}.f2}, … */
    private final AtomicInteger sequence = new AtomicInteger();

    private RunData(String run, Catalog catalog, List<TestUser> users, List<Playlist> playlists) {
        this.run = run;
        this.catalog = catalog;
        this.owner = users.get(0);
        this.fan = users.get(1);
        this.stranger = users.get(2);
        this.editor = users.get(3);
        this.viewer = users.get(4);
        this.plPrivate = playlists.get(0);
        this.plPublic = playlists.get(1);
        this.plFanned = playlists.get(2);
        this.plEmpty = playlists.get(3);
        this.plShared = playlists.get(4);
        this.created = users;
    }

    /** Creates the catalog lookups, users and playlists of §5.2. Deletes what it made if a step fails. */
    public static RunData create() {
        String run = TestConfig.get().run();
        Catalog catalog = Catalog.resolve();
        List<TestUser> users = new ArrayList<>();
        try {
            TestUser owner = signUp(users, "t" + run + ".owner", "Ana García", "MX");
            TestUser fan = signUp(users, "t" + run + ".fan", "Ben Carter", null);
            signUp(users, "t" + run + ".stranger", "Kenji Watanabe", null);
            TestUser editor = signUp(users, "t" + run + ".editor", "Diego Ramos", null);
            TestUser viewer = signUp(users, "t" + run + ".viewer", "Sofía López", null);

            Playlist hidden = owner.playlist("Hidden " + run, catalog.t123(), "Not for sharing.");
            Playlist shown = owner.playlist("Shown " + run, catalog.t123(), "Songs for the drive.");
            Playlist fanned = owner.playlist("Fanned " + run, catalog.t1(), catalog.t2());
            Playlist empty = owner.playlist("Empty " + run);
            Playlist shared = owner.playlist("Shared " + run, catalog.t1());

            owner.favorite(shown);
            fan.favorite(shown);
            // Public only through fan: the owner opens it up, fan favorites it, the owner steps back.
            owner.favorite(fanned);
            fan.favorite(fanned);
            owner.unfavorite(fanned);
            owner.addCollaborator(shared.id(), editor.username(), "editor");
            owner.addCollaborator(shared.id(), viewer.username(), "viewer");

            RunData data = new RunData(run, catalog, users, List.of(hidden, shown, fanned, empty, shared));
            LOG.info("Run {} ready: {}", run, users);
            return data;
        } catch (RuntimeException e) {
            users.forEach(RunData::deleteQuietly);
            throw e;
        }
    }

    private static TestUser signUp(List<TestUser> users, String username, String displayName, String country) {
        TestUser user = TestUser.signUp(username, displayName, country);
        users.add(user);
        return user;
    }

    static boolean deleteQuietly(TestUser user) {
        try {
            user.delete();
            return true;
        } catch (RuntimeException e) {
            LOG.warn("Couldn't delete {} ({}); make sweep removes leftovers", user, e.getMessage());
            return false;
        }
    }

    /** Next number for a fresh user or sign-up of this run. */
    int nextSequence() {
        return sequence.incrementAndGet();
    }

    public String run() {
        return run;
    }

    public Catalog catalog() {
        return catalog;
    }

    /** {@code owner}: Ana García (MX). Owns the fixture playlists; has {@code pl_public} as a favorite. */
    public TestUser owner() {
        return owner;
    }

    /** {@code fan}: Ben Carter. Has {@code pl_public} and {@code pl_fanned} as favorites. */
    public TestUser fan() {
        return fan;
    }

    /** {@code stranger}: Kenji Watanabe, no country, no relation to any fixture playlist. */
    public TestUser stranger() {
        return stranger;
    }

    /** {@code editor}: Diego Ramos, editor of {@code pl_shared} (collab cases). */
    public TestUser editor() {
        return editor;
    }

    /** {@code viewer}: Sofía López, viewer of {@code pl_shared} (collab cases). */
    public TestUser viewer() {
        return viewer;
    }

    /** The seed's {@code admin} (read-only, {@code seed} cases), when its password is configured. */
    public Optional<TestUser> admin() {
        TestConfig config = TestConfig.get();
        if (!config.hasAdmin()) {
            return Optional.empty();
        }
        return Optional.of(TestUser.existing(config.adminUsername().orElseThrow(), config.adminPassword().orElseThrow(), "admin"));
    }

    /** {@code pl_private}: {@code Hidden {run}}, t1–t3, private, {@code Not for sharing.} */
    public Playlist plPrivate() {
        return plPrivate;
    }

    /** {@code pl_public}: {@code Shown {run}}, t1–t3, favorited by owner and fan. */
    public Playlist plPublic() {
        return plPublic;
    }

    /** {@code pl_fanned}: {@code Fanned {run}}, t1–t2, public only through fan's favorite. */
    public Playlist plFanned() {
        return plFanned;
    }

    /** {@code pl_empty}: {@code Empty {run}}, no songs, private. */
    public Playlist plEmpty() {
        return plEmpty;
    }

    /** {@code pl_shared}: {@code Shared {run}}, t1, private, with editor and viewer. */
    public Playlist plShared() {
        return plShared;
    }

    /** {@code {missing}}: a username that doesn't exist. */
    public String missingUsername() {
        return "missing-" + run;
    }

    /** {@code {missing_id}}: a playlist ID that doesn't exist. */
    public static final long MISSING_ID = 999_999_999L;

    /** Deletes the fixture users (their playlists and favorites go with them). */
    @Override
    public void close() {
        long failed = created.stream().filter(u -> !deleteQuietly(u)).count();
        LOG.info("Run {} cleaned up: {} fixture users deleted, {} left", run, created.size() - failed, failed);
    }
}
