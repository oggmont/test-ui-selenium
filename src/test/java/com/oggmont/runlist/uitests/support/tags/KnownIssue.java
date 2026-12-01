package com.oggmont.runlist.uitests.support.tags;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/**
 * The case fails because the UI differs from the design, and the difference is described in
 * docs/FINDINGS.md under {@link #value()} (e.g. {@code F-01}). The test keeps asserting the
 * design. scripts/results-summary.py reports the failure as expected and a pass as "fixed? remove
 * the marker"; {@code -DexcludedGroups=known-issue} leaves them out.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("known-issue")
public @interface KnownIssue {

    /** The finding's ID in docs/FINDINGS.md, e.g. {@code F-01}. */
    String value();
}
