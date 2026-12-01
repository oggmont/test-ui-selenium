package com.oggmont.runlist.uitests.support.tags;

import org.junit.jupiter.api.parallel.ResourceLock;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/** Needs the UI's production image (nginx) on {@code PROD_IMAGE_URL} ({@code make stack-up-prod}). Opt-in. One at a time: nginx rate-limits per IP. */
@Target({ElementType.METHOD, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("prodimage")
@ResourceLock(Locks.PROD_IMAGE)
public @interface ProdImage {
}
