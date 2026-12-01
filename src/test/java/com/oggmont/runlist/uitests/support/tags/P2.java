package com.oggmont.runlist.uitests.support.tags;

import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/** Priority p2: every other case unless marked. Runs on every UI build. */
@Target({ElementType.METHOD, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("p2")
@Severity(SeverityLevel.NORMAL)
public @interface P2 {
}
