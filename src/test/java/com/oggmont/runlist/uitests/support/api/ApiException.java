package com.oggmont.runlist.uitests.support.api;

import tools.jackson.databind.JsonNode;

/** An API answer the setup didn't expect. {@code status} 0 means the API didn't answer at all. */
public final class ApiException extends RuntimeException {

    private final int status;
    private final String code;

    ApiException(String method, String path, int status, JsonNode body, String detail) {
        super("%s %s → %s%s".formatted(method, path, status == 0 ? "no answer" : status,
                detail != null ? ": " + detail : describe(body)));
        this.status = status;
        this.code = body.path("error").path("code").asString(null);
    }

    private static String describe(JsonNode body) {
        JsonNode error = body.path("error");
        if (error.isMissingNode()) {
            return ": " + body;
        }
        return " " + error.path("code").asString("") + ": " + error.path("message").asString("");
    }

    public int status() {
        return status;
    }

    /** The API's error code ({@code favorite_limit_reached}, …), or null. */
    public String code() {
        return code;
    }
}
