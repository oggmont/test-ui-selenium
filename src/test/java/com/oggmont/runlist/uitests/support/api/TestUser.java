package com.oggmont.runlist.uitests.support.api;

import com.oggmont.runlist.uitests.support.api.Api.Request;
import com.oggmont.runlist.uitests.support.config.TestConfig;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/**
 * A user of the run, and the §5.3 helpers that arrange state through the API as that user.
 *
 * <p>Thread-safe: run fixtures (owner, fan, stranger…) are shared by tests running in parallel.
 * Access tokens are reused for 10 minutes (they live 15). The refresh token of that session is
 * never used by this class, so it is handed to the browser once by {@link #newRefreshToken()}:
 * that saves one login, and one bcrypt check on the API, per test.
 */
public final class TestUser {

    public static final int MAX_TRACKS = 20;
    private static final Duration TOKEN_REUSE = Duration.ofMinutes(10);

    private final String username;
    private final String displayName;
    private final String email;
    private final String password;
    private final String countryCode;
    private final boolean owned;

    private String accessToken;
    private Instant tokenAt = Instant.EPOCH;
    private String spareRefreshToken;

    private TestUser(String username, String displayName, String password, String countryCode, boolean owned) {
        this.username = username;
        this.displayName = displayName;
        this.email = username + "@example.com";
        this.password = password;
        this.countryCode = countryCode;
        this.owned = owned;
    }

    /** {@code POST /users}: a new account with the run's password ({@code {pw}}). */
    public static TestUser signUp(String username, String displayName, String countryCode) {
        TestUser user = new TestUser(username, displayName, TestConfig.get().password(), countryCode, true);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("display_name", displayName);
        body.put("email", user.email);
        body.put("password", user.password);
        if (countryCode != null) {
            body.put("country_code", countryCode);
        }
        Api.request("POST", "/users", Request.with().body(body).expect(201));
        return user;
    }

    /** An account that exists already (the seed's admin, or a form sign-up). Never deleted unless asked. */
    public static TestUser existing(String username, String password, String displayName) {
        return new TestUser(username, displayName, password, null, false);
    }

    public String username() {
        return username;
    }

    public String displayName() {
        return displayName;
    }

    /** {@code {First}}: the first word of the display name, as the greeting and empty states use it. */
    public String firstName() {
        return displayName.strip().split("\\s+")[0];
    }

    public String email() {
        return email;
    }

    public String password() {
        return password;
    }

    public String countryCode() {
        return countryCode;
    }

    /** True for users this run signed up (and so must delete). */
    public boolean ownedByRun() {
        return owned;
    }

    @Override
    public String toString() {
        return username;
    }

    // ---- sessions ------------------------------------------------------------------------------

    /** {@code POST /auth/login}: {@code access_token}, {@code refresh_token}, {@code expires_in}. */
    public JsonNode login() {
        Map<String, Object> body = Map.of("username", username, "password", password);
        return Api.request("POST", "/auth/login", Request.with().body(body).expect(200)).body();
    }

    /**
     * A refresh token nobody has used: what fast login hands to the browser (§5.4). Never reuse
     * one: refresh tokens are single use, and the API revokes the whole session on a replay.
     */
    public synchronized String newRefreshToken() {
        if (spareRefreshToken != null) {
            String token = spareRefreshToken;
            spareRefreshToken = null;
            return token;
        }
        return login().path("refresh_token").asString();
    }

    private synchronized String token() {
        if (accessToken == null || Instant.now().isAfter(tokenAt.plus(TOKEN_REUSE))) {
            JsonNode session = login();
            accessToken = session.path("access_token").asString();
            spareRefreshToken = session.path("refresh_token").asString();
            tokenAt = Instant.now();
        }
        return accessToken;
    }

    public Api.Response call(String method, String path, Request request) {
        return Api.request(method, path, request.token(token()));
    }

    public JsonNode me() {
        return call("GET", "/me", Request.with()).body();
    }

    /** {@code POST /auth/logout}: revokes the session of that refresh token. */
    public static void revoke(String refreshToken) {
        Api.request("POST", "/auth/logout", Request.with().body(Map.of("refresh_token", refreshToken)).expect(200, 204));
    }

    /** {@code DELETE /me}; cascades to the user's playlists and favorites. A 401 means the account is gone already. */
    public void delete() {
        try {
            call("DELETE", "/me", Request.with().expect(200, 204));
        } catch (ApiException e) {
            if (e.status() != 401) {
                throw e;
            }
        }
    }

    // ---- playlists -----------------------------------------------------------------------------

    /** {@code playlist(user, name, songs)}: a private playlist. */
    public Playlist playlist(String name, List<Track> tracks, String description) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        if (description != null) {
            body.put("description", description);
        }
        if (tracks != null && !tracks.isEmpty()) {
            body.put("track_ids", tracks.stream().map(Track::id).toList());
        }
        JsonNode created = call("POST", "/playlists", Request.with().body(body).expect(201)).body();
        return new Playlist(created.path("playlist_id").asLong(), created.path("name").asString());
    }

    public Playlist playlist(String name, Track... tracks) {
        return playlist(name, List.of(tracks), null);
    }

    public JsonNode getPlaylist(long id) {
        return call("GET", "/playlists/" + id, Request.with()).body();
    }

    public String etag(long id) {
        return call("GET", "/playlists/" + id, Request.with()).etag();
    }

    /** The song names of a playlist, in order. */
    public List<String> trackNames(long id) {
        JsonNode items = call("GET", "/playlists/" + id + "/tracks", Request.with().query(Map.of("limit", 100))).body().path("items");
        List<String> names = new ArrayList<>();
        items.forEach(item -> names.add(item.path("track").path("name").asString(item.path("name").asString())));
        return names;
    }

    public int trackCount(long id) {
        return getPlaylist(id).path("track_count").asInt();
    }

    /** {@code POST /playlists/{id}/tracks} with the current {@code ETag}. */
    public void addTracks(long id, List<Long> trackIds) {
        String ifMatch = etag(id);
        call("POST", "/playlists/" + id + "/tracks",
                Request.with().body(Map.of("track_ids", trackIds)).header("If-Match", ifMatch).expect(201));
    }

    /** {@code fill(user, P, n)}: tops the playlist up to {@code n} songs from {@code {t_many}}. */
    public void fill(long id, int n, List<Long> many) {
        int want = Math.min(n, MAX_TRACKS) - trackCount(id);
        if (want > 0) {
            addTracks(id, many.subList(0, want));
        }
    }

    /** {@code rename(user, P, name)}: {@code PATCH /playlists/{P}} with {@code If-Match}. */
    public void rename(long id, String name) {
        String ifMatch = etag(id);
        call("PATCH", "/playlists/" + id, Request.with().body(Map.of("name", name)).header("If-Match", ifMatch));
    }

    public void deletePlaylist(long id) {
        call("DELETE", "/playlists/" + id, Request.with().expect(204, 404));
    }

    /** The playlists this user owns, as the API lists them. */
    public List<Playlist> ownedPlaylists() {
        JsonNode items = call("GET", "/me/playlists", Request.with().query(Map.of("role", "owner", "limit", 100))).body().path("items");
        List<Playlist> list = new ArrayList<>();
        items.forEach(p -> list.add(new Playlist(p.path("playlist_id").asLong(), p.path("name").asString())));
        return list;
    }

    /** {@code twenty_playlists(user)} and friends: tops the user up to {@code n} owned playlists. */
    public void playlistsUpTo(int n, String prefix) {
        int have = me().path("owned_playlist_count").asInt();
        for (int i = have; i < n; i++) {
            playlist(prefix + " " + (i + 1) + " " + TestConfig.get().run());
        }
    }

    /** Collaborators exist only in the API ({@code collab} cases). */
    public void addCollaborator(long id, String collaborator, String role) {
        call("PUT", "/playlists/" + id + "/collaborators/" + collaborator,
                Request.with().body(Map.of("role", role)).expect(200, 201));
    }

    // ---- favorites (the API's playlist follows) ------------------------------------------------

    public void favorite(long id) {
        call("PUT", "/me/following/playlists/" + id, Request.with().expect(200));
    }

    public void unfavorite(long id) {
        call("DELETE", "/me/following/playlists/" + id, Request.with().expect(200));
    }

    public void favorite(Playlist p) {
        favorite(p.id());
    }

    public void unfavorite(Playlist p) {
        unfavorite(p.id());
    }

    /** {@code five_favorites(user)}: own playlists {@code A {run}} … {@code E {run}}, each favorited. */
    public List<Playlist> fiveFavorites() {
        String run = TestConfig.get().run();
        List<Playlist> made = new ArrayList<>();
        for (String letter : List.of("A", "B", "C", "D", "E")) {
            Playlist p = playlist(letter + " " + run);
            favorite(p);
            made.add(p);
        }
        return made;
    }
}
