package com.oggmont.runlist.uitests.support.config;

import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The suite's settings, read once per run.
 *
 * <p>Each value is a JVM system property, else an environment variable, else a line of the
 * project's {@code .env}, else the default. Every URL passes {@link DevOnlyGuard} first, so no
 * configuration can point the suite at prod.
 *
 * @param uiUrl          {@code UI_URL}: the Vite dev server (default {@code http://localhost:5173})
 * @param apiUrl         {@code API_URL}: the API root with {@code /api/v1}, for setup and cleanup
 * @param prodImageUrl   {@code PROD_IMAGE_URL}: the UI's nginx image (only {@code prodimage} cases)
 * @param run            {@code {run}}: 6 hex characters, new for every run (or {@code RUN_ID})
 * @param headless       {@code HEADLESS}: {@code true} (default) runs Chrome without windows
 * @param slowMo         {@code SLOW_MO}: a pause after each page action in headed runs, to watch them
 * @param chromeBinary   {@code CHROME_BINARY}: a Chrome other than the installed stable one
 * @param adminUsername  {@code APP_ADMIN_USERNAME}: the seed's admin (only {@code seed} cases)
 * @param adminPassword  {@code APP_ADMIN_PASSWORD}: the same value as the API's {@code .env}
 * @param timeout        {@code TIMEOUT_SECONDS}: how long waits for the UI last (default 15 s)
 */
public record TestConfig(
        String uiUrl,
        String apiUrl,
        String prodImageUrl,
        String run,
        boolean headless,
        Duration slowMo,
        Optional<String> chromeBinary,
        Optional<String> adminUsername,
        Optional<String> adminPassword,
        Duration timeout) {

    private static volatile TestConfig instance;

    public static TestConfig get() {
        TestConfig config = instance;
        if (config == null) {
            synchronized (TestConfig.class) {
                config = instance;
                if (config == null) {
                    config = load(System.getenv(), DotEnv.read(Path.of(".env")));
                    instance = config;
                }
            }
        }
        return config;
    }

    static TestConfig load(Map<String, String> env, Map<String, String> dotEnv) {
        Lookup lookup = new Lookup(env, dotEnv);
        String ui = trimSlash(lookup.get("UI_URL").orElse("http://localhost:5173"));
        String api = trimSlash(lookup.get("API_URL").orElse("http://localhost:8081/api/v1"));
        String prod = trimSlash(lookup.get("PROD_IMAGE_URL").orElse("http://localhost:8082"));
        DevOnlyGuard.requireDev("UI_URL", ui);
        DevOnlyGuard.requireDev("API_URL", api);
        DevOnlyGuard.requireDev("PROD_IMAGE_URL", prod);
        String run = lookup.get("RUN_ID").filter(r -> r.matches("[0-9a-f]{6}")).orElseGet(TestConfig::newRunId);
        return new TestConfig(
                ui,
                api,
                prod,
                run,
                lookup.flag("HEADLESS", true),
                Duration.ofMillis(Long.parseLong(lookup.get("SLOW_MO").orElse("0"))),
                lookup.get("CHROME_BINARY"),
                lookup.get("APP_ADMIN_USERNAME"),
                lookup.get("APP_ADMIN_PASSWORD"),
                Duration.ofSeconds(Long.parseLong(lookup.get("TIMEOUT_SECONDS").orElse("15"))));
    }

    public boolean hasAdmin() {
        return adminUsername.isPresent() && adminPassword.isPresent();
    }

    /** {@code {pw}}: the password of every user the run creates. */
    public String password() {
        return "Test-pass-" + run;
    }

    private static String newRunId() {
        byte[] bytes = new byte[3];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static String trimSlash(String url) {
        return url.replaceAll("/+$", "");
    }

    private record Lookup(Map<String, String> env, Map<String, String> dotEnv) {

        Optional<String> get(String key) {
            String value = System.getProperty(key);
            if (isBlank(value)) {
                value = env.get(key);
            }
            if (isBlank(value)) {
                value = dotEnv.get(key);
            }
            return isBlank(value) ? Optional.empty() : Optional.of(value.strip());
        }

        boolean flag(String key, boolean fallback) {
            return get(key).map(v -> v.toLowerCase(Locale.ROOT).matches("1|true|yes|on")).orElse(fallback);
        }

        private static boolean isBlank(String value) {
            return value == null || value.isBlank();
        }
    }
}
