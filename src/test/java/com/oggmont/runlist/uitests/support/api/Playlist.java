package com.oggmont.runlist.uitests.support.api;

/** A playlist the setup created: its ID and name, enough to open and find it in the UI. */
public record Playlist(long id, String name) {

    /** The playlist page's path, {@code /playlists/{id}}. */
    public String path() {
        return "/playlists/" + id;
    }
}
