package com.oggmont.runlist.uitests.support.data;

import com.oggmont.runlist.uitests.support.api.Api;
import com.oggmont.runlist.uitests.support.api.Track;
import com.oggmont.runlist.uitests.support.config.TestConfig;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * The catalog placeholders of UI-Test-Design.md §5.5, resolved once per run. Songs are found by
 * slug and name, never by a hard-coded ID.
 *
 * @param t1     {@code {t1}} Come Together (the first track of Abbey Road)
 * @param t2     {@code {t2}} Something
 * @param t3     {@code {t3}}
 * @param t4     {@code {t4}}
 * @param t5     {@code {t5}}: what {@code touch(user, P)} adds
 * @param tMany  {@code {t_many}}: 21 distinct track IDs (none of t1…t5), for full playlists
 * @param qMany  {@code {q_many}}: a search with more than one page of results
 */
public record Catalog(Track t1, Track t2, Track t3, Track t4, Track t5, List<Long> tMany, String qMany) {

    /** {@code {q_known}} */
    public static final String Q_KNOWN = "come together";
    /** {@code {q_accent}} */
    public static final String Q_ACCENT = "jose jose";

    /** {@code {q_none}}: no results. */
    public static String qNone() {
        return "zzqx" + TestConfig.get().run();
    }

    public List<Track> t123() {
        return List.of(t1, t2, t3);
    }

    static Catalog resolve() {
        JsonNode album = Api.get("/artists/the-beatles/albums/abbey-road", null);
        JsonNode items = Api.get("/albums/" + album.path("album_id").asLong() + "/tracks", Map.of("limit", 5)).path("items");
        List<Track> tracks = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            JsonNode t = items.get(i);
            tracks.add(new Track(t.path("track_id").asLong(), t.path("name").asString()));
        }
        if (!tracks.get(0).name().equals("Come Together") || !tracks.get(1).name().equals("Something")) {
            throw new IllegalStateException("Unexpected catalog: Abbey Road starts with " + tracks.get(0).name()
                    + ", " + tracks.get(1).name() + ". The dev database isn't the seed the design expects.");
        }
        Set<Long> known = new HashSet<>(tracks.stream().map(Track::id).toList());
        Set<Long> many = new LinkedHashSet<>();
        for (int attempt = 0; many.size() < 21 && attempt < 10; attempt++) {
            Api.get("/tracks/random", Map.of("limit", 25)).path("items").forEach(item -> {
                long id = item.path("track_id").asLong();
                if (!known.contains(id)) {
                    many.add(id);
                }
            });
        }
        String qMany = "love";
        for (String q : List.of("love", "you", "the")) {
            if (Api.get("/tracks", Map.of("q", q, "limit", 1)).path("total").asInt() > 20) {
                qMany = q;
                break;
            }
        }
        return new Catalog(tracks.get(0), tracks.get(1), tracks.get(2), tracks.get(3), tracks.get(4),
                List.copyOf(many).subList(0, 21), qMany);
    }
}
