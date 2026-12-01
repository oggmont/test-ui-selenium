package com.oggmont.runlist.uitests.support.tags;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/** Blocks a request with Chrome DevTools ({@code Network.setBlockedURLs}). Chrome only, which is the suite. */
@Target({ElementType.METHOD, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("intercept")
public @interface Intercept {
}
