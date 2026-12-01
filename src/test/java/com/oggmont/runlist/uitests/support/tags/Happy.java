package com.oggmont.runlist.uitests.support.tags;

import io.qameta.allure.Story;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/** Category H, happy path (UI-Test-Design.md §8, §9): JUnit tag {@code happy}, Allure story. */
@Target({ElementType.METHOD, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("happy")
@Story("Happy path")
public @interface Happy {
}
