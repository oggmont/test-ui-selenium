package com.oggmont.runlist.uitests.support.tags;

import org.junit.jupiter.api.parallel.ResourceLock;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/** Don't run in parallel with the other cases that share its resource (the rate-limit case blocks this IP on nginx for a minute). */
@Target({ElementType.METHOD, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("serial")
@ResourceLock(Locks.PROD_IMAGE)
public @interface Serial {
}
