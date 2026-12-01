package com.oggmont.runlist.uitests.support.tags;

import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/** Priority p1 (smoke): every H1. Runs on every UI build. */
@Target({ElementType.METHOD, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("p1")
@Severity(SeverityLevel.CRITICAL)
public @interface P1 {
}
