package com.oggmont.runlist.uitests.support.tags;

import io.qameta.allure.Story;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/** Category E, empty input or an empty list (E1–E3): tag {@code empty}. */
@Target({ElementType.METHOD, ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Tag("empty")
@Story("Empty input or list")
public @interface Empty {
}
