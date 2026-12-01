package com.oggmont.runlist.uitests.support.tags;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/** Reads the seed's admin account (needs {@code APP_ADMIN_USERNAME}/{@code APP_ADMIN_PASSWORD}). Never writes. Opt-in. */
@Target({ElementType.METHOD, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("seed")
public @interface Seed {
}
