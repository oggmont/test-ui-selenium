package com.oggmont.runlist.uitests.support.tags;

import io.qameta.allure.Epic;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;

/**
 * The areas of UI-Test-Design.md §9, one per test class: {@code @Area.Auth} is the JUnit tag
 * {@code auth} (run one area with {@code -Dgroups=auth}) and the Allure epic. The one exception
 * is ROLE, tagged {@code roles}, because the design's tag {@code role} already means category F.
 */
public final class Area {

    private Area() {
    }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("auth") @Epic("AUTH Login, logout and session")
    public @interface Auth { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("sign") @Epic("SIGN Sign up")
    public @interface Sign { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("nav") @Epic("NAV Header, tabs and routes")
    public @interface Nav { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("home") @Epic("HOME Home")
    public @interface Home { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("song") @Epic("SONG Songs and search")
    public @interface Song { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("add") @Epic("ADD Add to playlist")
    public @interface Add { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("cre") @Epic("CRE Create playlist")
    public @interface Cre { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("disc") @Epic("DISC Discover")
    public @interface Disc { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("pl") @Epic("PL Playlist page")
    public @interface Pl { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("edit") @Epic("EDIT Edit details")
    public @interface Edit { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("fav") @Epic("FAV Favorites")
    public @interface Fav { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("prof") @Epic("PROF Profile")
    public @interface Prof { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    // Not "role": that's the tag of category F (a control that must not be there), as in the design.
    @Tag("roles") @Epic("ROLE API roles")
    public @interface Role { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("resp") @Epic("RESP Phone and tablet")
    public @interface Resp { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("a11y") @Epic("A11Y Accessibility smoke")
    public @interface A11y { }

    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE}) @Retention(RetentionPolicy.RUNTIME)
    @Tag("x") @Epic("X Cross-cutting")
    public @interface X { }
}
