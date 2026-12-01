package com.oggmont.runlist.uitests.support.data;

import com.oggmont.runlist.uitests.support.api.ApiException;
import com.oggmont.runlist.uitests.support.api.TestUser;
import com.oggmont.runlist.uitests.support.config.TestConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@code fresh} users of one test (UI-Test-Design.md §5.2): new accounts the test may change
 * freely. Closed by the extension right after the test, passed or failed, which deletes every
 * account the test created, also those it created through the Sign up form.
 */
public final class Fresh implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(Fresh.class);

    private final RunData data;
    private final List<TestUser> users = Collections.synchronizedList(new ArrayList<>());
    private final List<String> signUps = Collections.synchronizedList(new ArrayList<>());

    public Fresh(RunData data) {
        this.data = data;
    }

    /** {@code fresh}: a new user, Sofía López, no country. */
    public TestUser user() {
        return user("Sofía López");
    }

    /** A new user with this display name ({@code fresh2} is Diego Ramos in the design). */
    public TestUser user(String displayName) {
        return user(displayName, null);
    }

    public TestUser user(String displayName, String countryCode) {
        TestUser user = TestUser.signUp("t" + data.run() + ".f" + data.nextSequence(), displayName, countryCode);
        users.add(user);
        return user;
    }

    /**
     * A username for a sign-up through the form ({@code t{run}.s<n>}). If the account comes to
     * exist, it is deleted after the test like any fresh user.
     */
    public String signUpUsername() {
        String username = "t" + data.run() + ".s" + data.nextSequence();
        signUps.add(username);
        return username;
    }

    @Override
    public void close() {
        List<TestUser> toDelete = new ArrayList<>(users);
        for (String username : signUps) {
            toDelete.add(TestUser.existing(username, TestConfig.get().password(), username));
        }
        for (TestUser user : toDelete) {
            try {
                user.delete();
            } catch (ApiException e) {
                // A sign-up that never happened can't log in: nothing to delete.
                if (e.status() != 401) {
                    LOG.warn("Couldn't delete {}: {}", user, e.getMessage());
                }
            }
        }
    }
}
