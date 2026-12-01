package com.oggmont.runlist.uitests.support.browser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.LinkedBlockingDeque;

/**
 * A pool of Chrome disk cache directories, one per browser running at the same time.
 *
 * <p>Every test still gets a new Chrome with a new, empty profile (storage, cookies, session),
 * but its HTTP cache comes from the pool. The Vite dev server serves hundreds of unbundled
 * modules per page; without a cache every test downloads all of them again, which makes page
 * loads slow enough to time out with several browsers. A directory is only ever used by one
 * Chrome at a time.
 */
public final class CacheDirs {

    // Outside target/: a Chrome still shutting down must never block `mvn clean`.
    private static final Path ROOT = Path.of(System.getProperty("java.io.tmpdir"), "runlist-ui-selenium-chrome-cache");
    private static final LinkedBlockingDeque<Path> FREE = new LinkedBlockingDeque<>();
    private static int created;

    private CacheDirs() {
    }

    /** A free cache directory (a new one when all are in use). */
    public static synchronized Path take() {
        Path dir = FREE.pollFirst();
        if (dir == null) {
            dir = ROOT.resolve("slot-" + (++created));
            try {
                Files.createDirectories(dir);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return dir;
    }

    /** Gives a directory back once its Chrome has quit. */
    public static void release(Path dir) {
        if (dir != null) {
            FREE.offerFirst(dir);
        }
    }
}
