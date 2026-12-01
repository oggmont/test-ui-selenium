# test-ui-selenium

End-to-end tests of the **Runlist web UI** ([ui-react-runlist](https://github.com/oggmont/ui-react-runlist)) in **Java 21+, JUnit 6 and Selenium 4**, **Chrome only** (headless or in a visible window), built with the **Page Object** pattern from the test design [UI-Test-Design.md](https://github.com/oggmont/design-system-runlist/blob/main/UI-Test-Design.md).

Every case of the design (§11 and §12, **256 cases** in 39 flows) has a test; [docs/COVERAGE.md](docs/COVERAGE.md) maps each one.

> **Dev only.** The suite creates and deletes users and playlists. It runs against the local Docker stack (or the CI runner's own throwaway stack) and **refuses to start** if any URL points anywhere else. prod (GCP, free tier, real data) is never touched.

## What's inside

| | |
|---|---|
| Runner | JUnit 6 (Jupiter): tags for every design category, priority and area; classes and methods in parallel, one Chrome per test |
| Browser | Selenium 4.54, Chrome only. **Selenium Manager** finds the matching chromedriver (nothing to install). Headless by default, `HEADLESS=false` to watch |
| Locators | By **role and accessible name** (design §7) through XPath, `data-testid` only for text without a role ([docs/SELECTORS.md](docs/SELECTORS.md)), never CSS classes |
| Setup | Every test arranges its state through the REST API (`java.net.http` + Jackson 3) and signs in by **fast login** (a fresh refresh token in `sessionStorage`) |
| Network | Request blocking through the **Chrome DevTools Protocol** (version-independent `executeCdpCommand`), canned responses through **WebDriver BiDi** (`network.addIntercept` / `provideResponse`) |
| Waiting | **Awaitility** + AssertJ: `eventually(() -> assertThat(...))` retries until the UI gets there. No sleeps (an ArchUnit rule enforces it) |
| Accessibility | **axe-core** (Deque) on every screen and dialog |
| Reports | **Allure 3** with steps from the page objects, and on failure a screenshot, the URL, the page's HTML and the browser console |
| Guard rails | **ArchUnit** rules (tests use page objects, page objects don't assert, no CSS-class locators, no sleeps), a check that every test's tags agree with its case ID, the dev-only guard and its tests |
| CI | A **manual** GitHub Actions workflow that builds the whole dev stack inside the runner. Free tier |

## Quick start

Needs JDK 21+ (the Makefile finds one), Google Chrome, Docker and the sibling repos cloned next to this one (`db-postgresql-runlist`, `restapi-spring-runlist`, `ui-react-runlist`).

```bash
make env          # .env from .env.example (+ the seed admin's credentials from the API repo)
make stack-up     # DB + API + UI in Docker (reuses what's running)
make smoke        # p1: the happy path of every flow
make test         # everything but the opt-in groups (prodimage, seed)
make serve        # the Allure report in your browser
```

Watch it in a real Chrome window: `HEADLESS=false SLOW_MO=300 make one TEST=LoginTest`.

On macOS the UI's dev server is much faster run natively (`npm run dev` in ui-react-runlist) than in Docker; see [docs/RUNNING.md](docs/RUNNING.md#the-dev-stack).

## Selecting tests

JUnit tags (design §9) with Maven's `-Dgroups` / `-DexcludedGroups`, or the Makefile:

| Command | Runs |
|---|---|
| `make smoke` | `p1`: every H1 |
| `make regression` | `p1 \| p2`: every UI build |
| `make test` | everything except `prodimage` and `seed` |
| `make full` | everything (needs `make stack-up-prod` and the admin password) |
| `make green` | without the known UI differences ([docs/FINDINGS.md](docs/FINDINGS.md)) |
| `make area AREA=fav` | one area: `auth sign nav home song add cre disc pl edit fav prof roles resp a11y x` |
| `make tags TAGS='intercept \| mock'` | a tag expression: categories (`happy`, `invalid`, …), `phone`, `tablet`, `collab`, `known-issue` |
| `make one TEST='LoginTest#wrongPassword'` | one class or method |

## CI: GitHub Actions (manual)

**Actions → UI tests → Run workflow**, or `gh workflow run ui-tests.yml -f groups=p1`. The job checks out the four repos, builds the images with a layer cache, starts PostgreSQL, the API and the UI in the runner, runs the tests in headless Chrome, uploads the Allure report and fails on unexpected failures. Details and inputs: [docs/RUNNING.md](docs/RUNNING.md#ci-github-actions).

## Documentation

| | |
|---|---|
| [docs/RUNNING.md](docs/RUNNING.md) | Setup, the dev stack, every command, settings, CI and running the workflow locally |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | How the framework is built: life cycle, page objects, locators, data, cleanup |
| [docs/WRITING-TESTS.md](docs/WRITING-TESTS.md) | How to add a case: naming, tags, page objects, waiting, data |
| [docs/SELECTORS.md](docs/SELECTORS.md) | The `data-testid`s in ui-react-runlist and the locator rules |
| [docs/FINDINGS.md](docs/FINDINGS.md) | Where the UI differs from the design (the known issues) |
| [docs/COVERAGE.md](docs/COVERAGE.md) | Every design case and its test (generated) |

Sibling suites: [test-restapi-java](https://github.com/oggmont/test-restapi-java) (the API), test-ui-testcafe (the same UI cases in TestCafe).
