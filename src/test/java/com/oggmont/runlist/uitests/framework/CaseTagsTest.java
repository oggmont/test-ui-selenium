package com.oggmont.runlist.uitests.framework;

import static org.assertj.core.api.Assertions.assertThat;

import com.oggmont.runlist.uitests.support.junit.UiTest;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.support.AnnotationSupport;

/**
 * Every test's tags agree with its case ID (UI-Test-Design.md §9): the category letter, the
 * priority (every H1 is p1; L, P, mock, prodimage, collab, seed and A11Y are p3; the rest p2
 * unless the design marks them P3) and the area. So {@code -Dgroups=p1} really is the smoke run.
 */
@Tag("framework")
@DisplayName("Framework: case IDs and tags")
class CaseTagsTest {

    private static final Pattern ID = Pattern.compile("^UT-([A-Z0-9]+)-(\\d{2})(?:-([HUIENFLPR])(\\d+))? \\S");
    private static final Map<String, String> CATEGORY = Map.of(
            "H", "happy", "U", "unauth", "I", "invalid", "E", "empty", "N", "notfound",
            "F", "role", "L", "limit", "P", "stale", "R", "failure");
    private static final Set<String> P3_TAGS = Set.of("mock", "prodimage", "collab", "seed");

    @Test
    @DisplayName("Tags match the case IDs")
    void tagsMatchIds() throws Exception {
        List<String> problems = new ArrayList<>();
        int checked = 0;
        for (Class<?> type : testClasses()) {
            String flow = type.getAnnotation(DisplayName.class) == null ? "" : type.getAnnotation(DisplayName.class).value();
            Set<String> classTags = tags(type);
            for (Method method : type.getDeclaredMethods()) {
                if (!AnnotationSupport.isAnnotated(method, Test.class)
                        && !AnnotationSupport.isAnnotated(method, org.junit.jupiter.params.ParameterizedTest.class)) {
                    continue;
                }
                checked++;
                String where = type.getSimpleName() + "." + method.getName();
                DisplayName name = method.getAnnotation(DisplayName.class);
                Matcher id = name == null ? null : ID.matcher(name.value());
                if (id == null || !id.find()) {
                    problems.add(where + ": @DisplayName must start with a case ID");
                    continue;
                }
                String area = id.group(1);
                String letter = id.group(3);
                if (!flow.startsWith("UT-" + area + (area.equals("X") ? "" : "-" + id.group(2)))) {
                    problems.add(where + ": case " + name.value() + " isn't in its flow's class (" + flow + ")");
                }
                Set<String> all = new HashSet<>(classTags);
                all.addAll(tags(method));
                String areaTag = area.equals("ROLE") ? "roles" : area.toLowerCase();
                if (!classTags.contains(areaTag)) {
                    problems.add(where + ": class lacks area tag " + areaTag);
                }
                if (letter != null && !all.contains(CATEGORY.get(letter))) {
                    problems.add(where + ": letter " + letter + " needs tag " + CATEGORY.get(letter));
                }
                List<String> priorities = all.stream().filter(t -> t.matches("p[123]")).toList();
                if (priorities.size() != 1) {
                    problems.add(where + ": exactly one priority tag, found " + priorities);
                    continue;
                }
                String priority = priorities.get(0);
                boolean mustBeP3 = "L".equals(letter) || "P".equals(letter) || area.equals("A11Y")
                        || all.stream().anyMatch(P3_TAGS::contains);
                if (mustBeP3 && !priority.equals("p3")) {
                    problems.add(where + ": must be p3");
                } else if (!mustBeP3 && "H".equals(letter) && "1".equals(id.group(4)) && !priority.equals("p1")) {
                    problems.add(where + ": every H1 is p1");
                } else if (priority.equals("p1") && !("H".equals(letter) && "1".equals(id.group(4)))) {
                    problems.add(where + ": only H1 cases are p1");
                }
            }
        }
        assertThat(checked).as("test methods found").isGreaterThan(100);
        assertThat(problems).isEmpty();
    }

    private static Set<String> tags(java.lang.reflect.AnnotatedElement element) {
        Set<String> tags = new HashSet<>();
        AnnotationSupport.findRepeatableAnnotations(element, Tag.class).forEach(t -> tags.add(t.value()));
        return tags;
    }

    /** Every concrete UiTest subclass in the compiled test classes. */
    static List<Class<?>> testClasses() throws IOException, URISyntaxException, ClassNotFoundException {
        Path root = Path.of(UiTest.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<Class<?>> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(f -> f.toString().endsWith("Test.class")).toList()) {
                String name = root.relativize(file).toString().replace('/', '.').replace(".class", "");
                Class<?> type = Class.forName(name, false, CaseTagsTest.class.getClassLoader());
                if (UiTest.class.isAssignableFrom(type)) {
                    found.add(type);
                }
            }
        }
        return found;
    }
}
