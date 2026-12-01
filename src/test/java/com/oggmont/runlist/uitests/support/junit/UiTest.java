package com.oggmont.runlist.uitests.support.junit;

import com.oggmont.runlist.uitests.support.browser.Browser;
import com.oggmont.runlist.uitests.support.config.TestConfig;
import com.oggmont.runlist.uitests.support.data.Fresh;
import com.oggmont.runlist.uitests.support.data.RunData;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Base class of every UI test: one class per design flow ({@code UT-<AREA>-<NN>}), one method per
 * case, {@code @DisplayName} starting with the case ID.
 *
 * <p>Before each test {@link UiTestExtension} fills in:
 * <ul>
 *   <li>{@link #browser}: a new Chrome for this test only (quit after it),</li>
 *   <li>{@link #data}: the run's read-only fixtures and catalog (§5.2, §5.5),</li>
 *   <li>{@link #fresh}: this test's own new users (deleted after it),</li>
 *   <li>{@link #run}: the run ID ({@code {run}}), part of every name the test creates.</li>
 * </ul>
 */
@ExtendWith(UiTestExtension.class)
public abstract class UiTest {

    protected Browser browser;
    protected RunData data;
    protected Fresh fresh;
    protected TestConfig config;
    protected String run;

    final void attach(Browser browser, RunData data, Fresh fresh, TestConfig config) {
        this.browser = browser;
        this.data = data;
        this.fresh = fresh;
        this.config = config;
        this.run = data.run();
    }
}
