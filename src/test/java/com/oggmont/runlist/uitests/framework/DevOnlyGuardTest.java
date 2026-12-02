package com.oggmont.runlist.uitests.framework;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.oggmont.runlist.uitests.support.config.DevOnlyGuard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The suite can never be pointed at prod (UI-Test-Design.md §3). */
@Tag("framework")
@DisplayName("Framework: dev-only guard")
class DevOnlyGuardTest {

    @ParameterizedTest(name = "accepts {0}")
    @ValueSource(strings = {"http://localhost:5173", "http://127.0.0.1:8081/api/v1", "http://music-ui:5173",
        "http://music-api:8080/api/v1", "http://music-ui-prod:8080", "http://host.docker.internal:8081/api/v1"})
    void acceptsDev(String url) {
        assertThatCode(() -> DevOnlyGuard.requireDev("UI_URL", url)).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "refuses {0}")
    @ValueSource(strings = {"https://runlist-ui-123456789012.us-central1.run.app", "https://example.com",
        "http://localhost.evil.com:5173", "ftp://localhost/x", "http://user:pw@localhost:5173", "not a url"})
    void refusesEverythingElse(String url) {
        assertThatThrownBy(() -> DevOnlyGuard.requireDev("UI_URL", url))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Refusing to run");
    }
}
