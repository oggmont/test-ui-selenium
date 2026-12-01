package com.oggmont.runlist.uitests.pages.components;

import com.oggmont.runlist.uitests.pages.Component;
import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.locate.Aria;
import io.qameta.allure.Step;
import java.util.List;
import org.openqa.selenium.By;

/**
 * Favoriting a sixth playlist (D-07): dialog {@code Your favorites are full}, a radiogroup
 * {@code Favorite to replace} with one radio per favorite and what happens to it, Cancel and
 * Replace.
 */
public final class ReplaceDialog extends Component {

    /** One row: the playlist's name and its consequence ("by you · becomes private"). */
    public record Option(String name, String meta) {
    }

    private static final By OPTION = Aria.testId("replace-option");
    private static final By REPLACE = Aria.button("Replace");

    public ReplaceDialog(Browser browser) {
        super(browser, Aria.dialog("Your favorites are full"));
    }

    public boolean isOpen() {
        return !browser.driver().findElements(Aria.dialog("Your favorites are full")).isEmpty();
    }

    public String text() {
        return textOf(rootElement());
    }

    public boolean hasRadioGroup() {
        return isPresent(Aria.role("radiogroup", "Favorite to replace"));
    }

    public int radioCount() {
        return findAll(By.xpath(".//input[@type='radio']")).size();
    }

    public List<Option> options() {
        return findAll(OPTION).stream()
                .map(o -> new Option(textOf(o.findElement(By.tagName("b"))),
                        textOf(o.findElement(By.cssSelector("[data-testid='replace-meta']")))))
                .toList();
    }

    public String meta(String name) {
        return options().stream().filter(o -> o.name().equals(name)).findFirst()
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("No option " + name)).meta();
    }

    public boolean isReplaceDisabled() {
        return find(REPLACE).getDomAttribute("disabled") != null;
    }

    @Step("Replace: pick {name}")
    public void pick(String name) {
        click(By.xpath(".//*[@data-testid='replace-option'][.//b[normalize-space(.)=" + Aria.literal(name) + "]]"));
    }

    @Step("Replace")
    public void replace() {
        click(REPLACE);
    }

    @Step("Cancel")
    public void cancel() {
        click(Aria.button("Cancel"));
    }
}
