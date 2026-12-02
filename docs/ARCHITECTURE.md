# Architecture

```
src/test/java/com/oggmont/runlist/uitests/
├── support/
│   ├── config/    TestConfig (system property > env > .env > default), DevOnlyGuard, DotEnv
│   ├── api/       Api (java.net.http + Jackson 3), TestUser (the §5.3 helpers), Playlist, Track
│   ├── data/      RunData (catalog + read-only fixtures, once per run), Catalog (§5.5), Fresh (per-test users)
│   ├── browser/   DriverFactory (Chrome), Browser (one test's Chrome), Network (CDP block, BiDi mock), Viewport
│   ├── junit/     UiTestExtension (life cycle), UiTest (base class)
│   ├── locate/    Aria (role + accessible name → XPath)
│   ├── wait/      Eventually (Awaitility: eventually / stays)
│   ├── a11y/      Axe (axe-core)
│   └── tags/      @Happy @P1 @Area.Auth @Intercept @Mock @Phone @KnownIssue("F-03") …
├── pages/         Page objects: LoginPage, SignupPage, HomePage, SongsPage, DiscoverPage, PlaylistPage,
│   │              ProfilePage, NotFoundPage (+ Component, Page bases)
│   └── components/ Header, GuestHeader, TabBar, Toast, States, SongTable, CardList, AddMenu,
│                   PlaylistFormDialog, ConfirmDialog, ReplaceDialog, LoginPromptDialog
├── auth/ signup/ nav/ home/ songs/ add/ create/ discover/ playlist/ edit/ favorites/ profile/
│   roles/ responsive/ a11y/ cross/      one test class per design flow, one method per case
└── framework/     ArchitectureTest (ArchUnit), CaseTagsTest, DevOnlyGuardTest
```

## Life cycle

`UiTestExtension` (registered by `UiTest`) does everything around a test:

1. **Once per run**, in JUnit's root store (so once even with parallel classes): the dev-only guard, a warm-up of the Vite dev server (it compiles every screen's module once, so the first test doesn't time out), then `RunData.create()`: the catalog lookups and the fixture users and playlists of design §5.2. A failed setup is remembered; every class then fails at once with the cause. The root store closes `RunData` after the last test, which deletes the fixture users.
2. **Before each test**: a new Chrome (`DriverFactory`), the viewport from `@Phone`/`@Tablet` (Chrome device metrics emulation: exact in headless and headed), WebDriver BiDi only for `@Mock` tests, a `Fresh` for the test's own users, and Allure labels (flow as feature, a link to the design, the finding of a known issue). `prodimage` and `seed` cases check their prerequisite and fail with a clear message.
3. **On a failure**: a screenshot, the URL, the page's HTML and the browser console go into the Allure report.
4. **After each test**, always: Chrome quits, then the test's users are deleted.

## Page objects

- `Component` is the base: lookups relative to a scope (the page, a dialog, a section). **Reads never wait** (they report the page as it is now); **actions wait** until the element can take them (shown, enabled, not covered). Tests wrap reads in `eventually(...)`, which retries until the assertion holds.
- Page objects never assert (an ArchUnit rule). They return plain values or small records (`SongTable.Row`, `CardList.Card`, `AddMenu.Item`, `ReplaceDialog.Option`); lists are read in one `executeScript` call, so a re-render between reads can't produce a mix.
- Tests never use `By`, `WebElement` or `WebDriver` (an ArchUnit rule): every locator lives in `pages/`.
- Typing replaces text with real key presses (React's controlled inputs ignore `clear()`).
- Key actions are annotated `@Step`; AspectJ weaves them into Allure steps.

## Locators

Design §7: by role and accessible name first. `Aria` builds relative XPaths (`.//…`) that approximate the accessible name the way the app sets it: `aria-label`, else the text of what `aria-labelledby` names, else the element's own text. Fields are found through their `<label>`. Text that has no role or name uses the `data-testid`s listed in [SELECTORS.md](SELECTORS.md). CSS classes are never used (an ArchUnit rule forbids `By.className`).

## Data

- `TestUser` wraps one account: signs up (`POST /users`, password `Test-pass-{run}`), logs in, caches its access token for 10 minutes and hands the unused refresh token of that session to the browser once (saves one bcrypt login per test). It has the §5.3 helpers: `playlist`, `favorite`, `fiveFavorites`, `fill`, `addTracks` (touch), `rename`, `playlistsUpTo`, `addCollaborator`.
- **Fast login** (`Browser.signInAs`): a new refresh token goes into `sessionStorage['runlist.refresh_token']` through a CDP `Page.addScriptToEvaluateOnNewDocument` script (removed right after), so it's there before the app's code runs, in **one** page load. Never a replayed token: the API revokes the whole session on a replay.
- Names carry the run ID (`Shown a3f09c`); usernames are `t{run}.owner`, `t{run}.f7`, `t{run}.s12`, so `make sweep` can find leftovers.
- Fixtures are read-only. A case that writes gets `fresh.user()` (Sofía López) or `fresh.user("Diego Ramos")` (`fresh2`).

## Network

- **Blocking** (`intercept` cases): `Network.setBlockedURLs` through `ChromeDriver.executeCdpCommand`. That command doesn't depend on the Chrome version, so the suite needs no `selenium-devtools-vNNN` artifact and keeps working when Chrome updates.
- **Mocking** (`mock` cases): WebDriver BiDi `network.addIntercept` + `network.provideResponse`. The answer is sent from a separate thread: a BiDi command sent from inside its own event callback would deadlock.
- **Counting requests** (double click, Cancel sends nothing): Chrome's performance log (`Network.requestWillBeSent` events), again version-independent. Only tests marked `@CountsRequests` turn it on: chromedriver then processes every network event, which slows a Vite dev page down badly with several browsers.
- **Clipboard** (Copy link): `Browser.grantPermissions` through CDP; the test accepts the app's fallback when Chrome refuses.

## Speed

Every test gets a new Chrome with a new profile, but the HTTP cache comes from a small pool of disk cache directories (`CacheDirs`, one per browser running at the same time, in the system temp directory, outside `target/`). The Vite dev server serves hundreds of unbundled modules per page; with an empty cache each test would download and parse all of them again. Fast login needs a single page load.

## Parallelism

JUnit runs classes and methods concurrently (`junit-platform.properties`), `-Dparallelism` wide (3 by default). Each test has its own Chrome and its own users, so nothing is shared but the read-only fixtures. `prodimage` cases share one `@ResourceLock`: nginx rate-limits per IP.

## Why these tools

| Choice | Why |
|---|---|
| JUnit 6 + tags | The design's categories, priorities and areas map 1:1 to tags; Maven selects with `-Dgroups` |
| Selenium Manager | No driver binaries to install or pin, locally or in CI |
| CDP via `executeCdpCommand`, BiDi for mocks | Version-independent; BiDi is the W3C successor to CDP |
| Awaitility + AssertJ | Waiting assertions with the assertion's own failure message; `stays()` for "nothing happens" without sleeping |
| axe-core | The design's accessibility smoke (§11.15) |
| ArchUnit | Keeps the Page Object rules true as the suite grows |
| Allure 3 | One self-contained HTML report with steps and failure evidence |
| `java.net.http` + Jackson | Setup needs only a few calls; no REST framework |
