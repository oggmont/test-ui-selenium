package com.oggmont.runlist.uitests.support.locate;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.openqa.selenium.By;

/**
 * Locators by role and accessible name (UI-Test-Design.md §7), the way a person or a screen
 * reader finds things, then by label, then by text. {@code data-testid} only for text that has no
 * role or name (a badge, a meta line, a count), and never a CSS class: CSS Modules hash class
 * names and they change with every build.
 *
 * <p>Every locator is a relative XPath ({@code .//…}), so it works on the whole page
 * ({@code driver.findElement}) and inside a scope ({@code dialog.findElement}). The accessible
 * name is approximated the way the app builds it: {@code aria-label}, else the text of the
 * element(s) {@code aria-labelledby} names, else the element's own text.
 */
public final class Aria {

    private Aria() {
    }

    // ---- names -----------------------------------------------------------------------------------

    /** An XPath string literal for any text, quotes included ({@code concat()} when it has both kinds). */
    public static String literal(String text) {
        if (!text.contains("'")) {
            return "'" + text + "'";
        }
        if (!text.contains("\"")) {
            return "\"" + text + "\"";
        }
        return "concat(" + Arrays.stream(text.split("'", -1)).map(part -> "'" + part + "'")
                .collect(Collectors.joining(", \"'\", ")) + ")";
    }

    /** XPath predicate: the element's accessible name is exactly {@code name} (whitespace-normalized). */
    public static String named(String name) {
        String n = literal(name);
        return "[normalize-space(@aria-label)=" + n
                + " or (not(@aria-label) and @aria-labelledby and normalize-space(id(@aria-labelledby))=" + n + ")"
                + " or (not(@aria-label) and not(@aria-labelledby) and (normalize-space(.)=" + n
                // Content hidden from assistive tech (an avatar's initials) isn't part of the name:
                // the visible part is a child with exactly the name, and the text ends with it.
                + " or (.//*[@aria-hidden='true'] and .//*[normalize-space(.)=" + n + "][not(ancestor-or-self::*[@aria-hidden='true'])]"
                + " and substring(normalize-space(.), string-length(normalize-space(.)) - string-length(" + n + ") + 1)=" + n + ")))]";
    }

    /** XPath predicate: the accessible name starts with {@code prefix}. */
    public static String namedStarting(String prefix) {
        String p = literal(prefix);
        return "[starts-with(normalize-space(@aria-label), " + p + ")"
                + " or (not(@aria-label) and @aria-labelledby and starts-with(normalize-space(id(@aria-labelledby)), " + p + "))"
                + " or (not(@aria-label) and not(@aria-labelledby) and starts-with(normalize-space(.), " + p + "))]";
    }

    // ---- roles -----------------------------------------------------------------------------------

    private static final String BUTTON = ".//*[self::button or @role='button']";
    private static final String LINK = ".//*[(self::a and @href) or @role='link']";

    public static By button(String name) {
        return By.xpath(BUTTON + named(name));
    }

    public static By buttonStarting(String prefix) {
        return By.xpath(BUTTON + namedStarting(prefix));
    }

    public static By link(String name) {
        return By.xpath(LINK + named(name));
    }

    public static By heading(String name) {
        return By.xpath(".//*[self::h1 or self::h2 or self::h3 or self::h4 or @role='heading']" + named(name));
    }

    public static By heading(int level) {
        return By.xpath(".//h" + level);
    }

    public static By heading(int level, String name) {
        return By.xpath(".//h" + level + named(name));
    }

    public static By menuItem(String name) {
        return By.xpath(".//*[@role='menuitem']" + named(name));
    }

    public static By menu() {
        return By.xpath(".//*[@role='menu']");
    }

    public static By dialog(String name) {
        return By.xpath(".//*[@role='dialog']" + named(name));
    }

    public static By alertDialog(String name) {
        return By.xpath(".//*[@role='alertdialog']" + named(name));
    }

    public static By anyDialog() {
        return By.xpath(".//*[@role='dialog' or @role='alertdialog']");
    }

    public static By navigation(String name) {
        return By.xpath(".//*[self::nav or @role='navigation']" + named(name));
    }

    public static By table(String name) {
        return By.xpath(".//*[@role='table']" + named(name));
    }

    public static By list(String name) {
        return By.xpath(".//*[self::ul or self::ol or @role='list']" + named(name));
    }

    public static By listItems() {
        return By.xpath("./*[self::li or @role='listitem']");
    }

    public static By role(String role) {
        return By.xpath(".//*[@role=" + literal(role) + "]");
    }

    public static By role(String role, String name) {
        return By.xpath(".//*[@role=" + literal(role) + "]" + named(name));
    }

    public static By alert() {
        return role("alert");
    }

    public static By status() {
        return role("status");
    }

    public static By radio(String name) {
        return By.xpath(".//input[@type='radio'][@id = //label[normalize-space(.)=" + literal(name) + "]/@for"
                + " or ancestor::label[.//*[normalize-space(.)=" + literal(name) + "]]]");
    }

    // ---- fields ------------------------------------------------------------------------------------

    /**
     * An input, textarea or select by its label's text: exact, or the label's start when it has an
     * "(optional)" part ("Country (optional)" is found by {@code Country}).
     */
    public static By field(String label) {
        String l = literal(label);
        String control = ".//*[self::input or self::textarea or self::select]";
        return By.xpath(control + "[@id = //label[normalize-space(.)=" + l + " or starts-with(normalize-space(.), concat(" + l
                + ", ' ('))]/@for or normalize-space(@aria-label)=" + l + "]");
    }

    // ---- text and test IDs -------------------------------------------------------------------------

    /** The innermost element whose whole text is exactly {@code text}. */
    public static By text(String text) {
        String t = literal(text);
        return By.xpath(".//*[normalize-space(.)=" + t + " and not(.//*[normalize-space(.)=" + t + "])]");
    }

    /** The innermost element whose text starts with {@code prefix}. */
    public static By textStarting(String prefix) {
        String p = literal(prefix);
        return By.xpath(".//*[starts-with(normalize-space(.), " + p + ") and not(.//*[starts-with(normalize-space(.), " + p + ")])]");
    }

    /** {@code [data-testid=id]}: only for text without a role or name (docs/SELECTORS.md). */
    public static By testId(String id) {
        return By.cssSelector("[data-testid='" + id + "']");
    }
}
