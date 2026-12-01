package com.oggmont.runlist.uitests.support.config;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

/**
 * Refuses to run the suite against anything but the local dev stack (UI-Test-Design.md §3).
 *
 * <p>prod (GCP project runlist-514701, Cloud Run) is on the free tier and holds real data. The suite
 * creates and deletes users and playlists, so it must never reach it. There is deliberately no
 * switch to turn this off: a host that isn't this machine or the local Docker network is refused.
 */
public final class DevOnlyGuard {

    /**
     * This machine, the containers of the local Docker network {@code music-db_default}, and
     * {@code host.docker.internal} (this machine as seen from a container, for {@code act}).
     */
    public static final Set<String> DEV_HOSTS = Set.of(
            "localhost", "127.0.0.1", "::1", "[::1]",
            "music-ui", "music-ui-prod", "music-api",
            "host.docker.internal");

    private DevOnlyGuard() {
    }

    /** Returns the URL when it is dev; throws otherwise. {@code name} is the setting, for the message. */
    public static URI requireDev(String name, String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw refused(name, url, "it isn't a URL");
        }
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equals("http") || scheme.equals("https"))) {
            throw refused(name, url, "the scheme must be http or https");
        }
        String host = uri.getHost();
        if (host == null || !DEV_HOSTS.contains(host.toLowerCase(Locale.ROOT))) {
            throw refused(name, url, "the host must be one of " + DEV_HOSTS);
        }
        if (uri.getUserInfo() != null) {
            throw refused(name, url, "credentials in the URL are not allowed");
        }
        return uri;
    }

    private static IllegalStateException refused(String name, String url, String why) {
        return new IllegalStateException("""
                Refusing to run: %s=%s is not the local dev stack (%s).
                These tests create and delete data. They run against dev only (Docker on this machine,
                or the CI runner's own throwaway stack), never against prod. See docs/RUNNING.md."""
                .formatted(name, url, why));
    }
}
