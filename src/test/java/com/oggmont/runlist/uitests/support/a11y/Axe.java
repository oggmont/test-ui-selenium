package com.oggmont.runlist.uitests.support.a11y;

import com.deque.html.axecore.results.Results;
import com.deque.html.axecore.results.Rule;
import com.deque.html.axecore.selenium.AxeBuilder;
import com.oggmont.runlist.uitests.support.browser.Browser;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Accessibility smoke (UT-A11Y-01): axe-core 4 run in the page by Deque's Selenium integration,
 * on the whole document, so an open dialog is checked with the page behind it.
 */
public final class Axe {

    private static final Set<String> BLOCKING = Set.of("serious", "critical");

    private Axe() {
    }

    /** The serious and critical violations on the page now, each as "impact id: help → targets". Also attached to the report. */
    public static List<String> seriousViolations(Browser browser, String label) {
        return seriousViolations(browser, label, false);
    }

    /**
     * As {@link #seriousViolations(Browser, String)}; with {@code exceptAvatarContrast}, the
     * {@code color-contrast} findings on avatars are left out and attached separately as F-05
     * (docs/FINDINGS.md): whether they show depends on the run's random usernames, so a case
     * can't fail on them reliably.
     */
    public static List<String> seriousViolations(Browser browser, String label, boolean exceptAvatarContrast) {
        Results results = new AxeBuilder().analyze(browser.driver());
        List<Rule> serious = results.getViolations().stream().filter(rule -> BLOCKING.contains(rule.getImpact())).toList();
        if (exceptAvatarContrast) {
            List<String> f05 = serious.stream().filter(Axe::onlyAvatarContrast).map(Axe::describe).toList();
            if (!f05.isEmpty()) {
                Allure.attachment("F-05 avatar contrast (not failed: depends on the usernames)", "text/plain",
                        String.join("\n", f05), AttachmentOptions.withFileExtension("txt"));
            }
            serious = serious.stream().filter(rule -> !onlyAvatarContrast(rule)).toList();
        }
        List<String> found = serious.stream().map(Axe::describe).toList();
        if (!found.isEmpty()) {
            Allure.attachment("axe " + label, "text/plain", String.join("\n", found), AttachmentOptions.withFileExtension("txt"));
        }
        return found;
    }

    private static boolean onlyAvatarContrast(Rule rule) {
        return rule.getId().equals("color-contrast")
                && rule.getNodes().stream().allMatch(n -> String.valueOf(n.getHtml()).contains("data-testid=\"avatar\""));
    }

    private static String describe(Rule rule) {
        String targets = rule.getNodes().stream().limit(5).map(n -> String.valueOf(n.getTarget())).collect(Collectors.joining(", "));
        return rule.getImpact() + " " + rule.getId() + ": " + rule.getHelp() + " → " + targets;
    }
}
