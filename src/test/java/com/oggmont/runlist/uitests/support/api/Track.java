package com.oggmont.runlist.uitests.support.api;

/** A song of the catalog: the API's {@code track_id} and its name as the UI shows it. */
public record Track(long id, String name) {
}
