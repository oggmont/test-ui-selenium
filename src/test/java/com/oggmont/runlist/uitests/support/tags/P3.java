package com.oggmont.runlist.uitests.support.tags;

import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/** Priority p3: L and P cases, mock, prodimage, collab, seed, A11Y and slow cases. Nightly or before pushing to main. */
@Target({ElementType.METHOD, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("p3")
@Severity(SeverityLevel.MINOR)
public @interface P3 {
}
