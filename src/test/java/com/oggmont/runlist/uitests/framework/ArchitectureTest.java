package com.oggmont.runlist.uitests.framework;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * The suite's design rules, checked on the compiled classes (ArchUnit). They keep the Page Object
 * pattern honest as the suite grows: tests talk to page objects, page objects never assert, and
 * nothing waits by sleeping or finds elements by CSS class.
 */
@Tag("framework")
@DisplayName("Framework: architecture rules")
class ArchitectureTest {

    private static final String ROOT = "com.oggmont.runlist.uitests";
    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.ONLY_INCLUDE_TESTS)
            .importPackages(ROOT);

    /** The test classes: everything but the framework, pages and support packages. */
    private static final String[] TESTS = {
        ROOT + ".auth..", ROOT + ".signup..", ROOT + ".nav..", ROOT + ".home..", ROOT + ".songs..",
        ROOT + ".add..", ROOT + ".create..", ROOT + ".discover..", ROOT + ".playlist..", ROOT + ".edit..",
        ROOT + ".favorites..", ROOT + ".profile..", ROOT + ".roles..", ROOT + ".responsive..", ROOT + ".a11y..",
        ROOT + ".cross..",
    };

    @Test
    @DisplayName("Tests don't touch Selenium elements or locators: page objects do")
    void testsUsePageObjects() {
        noClasses().that().resideInAnyPackage(TESTS)
                .should().dependOnClassesThat().haveFullyQualifiedName("org.openqa.selenium.By")
                .orShould().dependOnClassesThat().haveFullyQualifiedName("org.openqa.selenium.WebElement")
                .orShould().dependOnClassesThat().haveFullyQualifiedName("org.openqa.selenium.WebDriver")
                .because("locators and element handling belong in page objects (pages package)")
                .check(CLASSES);
    }

    @Test
    @DisplayName("Page objects don't assert")
    void pagesDontAssert() {
        noClasses().that().resideInAPackage(ROOT + ".pages..")
                .should().dependOnClassesThat().resideInAnyPackage("org.assertj..", "org.junit.jupiter.api..")
                .because("page objects say what's on the page; tests decide what's expected")
                .check(CLASSES);
    }

    @Test
    @DisplayName("Nothing finds elements by CSS class")
    void noCssClassLocators() {
        noClasses().should().callMethod(org.openqa.selenium.By.class, "className", String.class)
                .because("CSS Modules hash class names on every build (UI-Test-Design.md §7)")
                .check(CLASSES);
    }

    @Test
    @DisplayName("Tests and pages don't sleep: they wait for conditions")
    void noSleepingInTestsOrPages() {
        noClasses().that().resideInAnyPackage(TESTS).or().resideInAPackage(ROOT + ".pages..")
                .and().doNotHaveSimpleName("LoginTest") // UT-AUTH-01-L1 waits out nginx's one-minute block on purpose
                .should().callMethod(Thread.class, "sleep", long.class)
                .orShould().callMethod(Thread.class, "sleep", java.time.Duration.class)
                .because("UI-Test-Design.md §4.7: wait for conditions, never sleep")
                .check(CLASSES);
    }

    @Test
    @DisplayName("Only the API helpers reach the network directly")
    void onlySupportCallsTheApi() {
        noClasses().that().resideInAPackage(ROOT + ".pages..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + ".support.api..")
                .because("page objects drive the browser; setup goes through support.api")
                .check(CLASSES);
    }
}
