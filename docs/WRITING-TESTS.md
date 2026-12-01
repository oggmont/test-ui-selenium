# Writing tests

## Where a case goes

One test class per design flow, one method per case, in the area's package:

```java
@Area.Pl
@DisplayName("UT-PL-04 Copy link")              // the flow: ID and title as in the design
class CopyLinkTest extends UiTest {

    @Test @RoleCheck @P2                         // category and priority tags
    @DisplayName("UT-PL-04-F1 Private can't be shared")   // the case: ID first
    void privateCantBeShared() {
        browser.signInAs(data.owner(), data.plPrivate().path());
        PlaylistPage page = new PlaylistPage(browser);
        eventually(() -> assertThat(page.copyLinkDisabled()).isEqualTo("true"));
        assertThat(page.copyLinkTitle()).isEqualTo("Private playlists can't be shared.");
    }
}
```

- IDs are stable: add new ones, never renumber. Methods run in ID order inside a class.
- Data-driven cases are `@ParameterizedTest(name = "UT-NAV-02-U1 Redirect to Login [{0}]")`.
- After adding cases: `make coverage` (regenerates [COVERAGE.md](COVERAGE.md); `scripts/coverage.py` fails when a design case has no test).

## Tags (design §9)

| Tag annotation | When |
|---|---|
| `@Happy @Unauth @Invalid @Empty @NotFound @RoleCheck @Limit @Stale @Failure` | The case's letter: H U I E N F L P R |
| `@P1` | Every H1 (the smoke run) |
| `@P3` | L and P cases, `mock`, `prodimage`, `collab`, `seed`, A11Y, and cases the design marks (P3) |
| `@P2` | Everything else |
| `@Intercept` | Blocks a request (`browser.network().block(...)`) |
| `@Mock` | Answers a request (`browser.network().mockJson(...)`); starts the browser with BiDi |
| `@ProdImage`, `@Seed`, `@Collab` | Needs the nginx image / the seed admin / the collaborator fixtures |
| `@Phone`, `@Tablet` | Runs at 390 × 844 / 700 × 1000 |
| `@KnownIssue("F-nn")` | The UI differs from the design (see below) |

`framework/CaseTagsTest` fails when tags and IDs disagree (wrong category, an H1 that isn't p1, a mock case that isn't p3…).

## The rules

1. **Assert the design**, word for word, not what the UI happens to do. When the UI differs, keep the assertion, add `@KnownIssue("F-nn")` and describe it in [FINDINGS.md](FINDINGS.md) (what the design says, what the build does, why, a proposed fix). Check it fails for that reason.
2. **Each case creates what it changes.** `fresh.user()` for a writer; fixtures (`data.owner()`, `data.plPublic()`…) are read-only. Arrange state through the API (`me.playlist(...)`, `me.favorite(...)`), not by clicking through other screens.
3. **Sign in fast**: `browser.signInAs(user, path)`. Only the Login and Sign up cases use the forms.
4. **No order between tests.** "After H1" in the design means: repeat H1's steps in this test (a private helper).
5. **Wait for conditions, never sleep**: `eventually(() -> assertThat(page.x()).isEqualTo(...))`. For "nothing happens within N", use `Eventually.stays(duration, assertion)`. Error states appear after the app's retries: `eventually(Eventually.FAILURE_STATE, ...)`.
6. **Random content by shape**, never by which song or playlist appears. No absolute counts on shared data.
7. **Locators live in page objects.** Tests don't import `By`, `WebElement` or `WebDriver` (ArchUnit). Page objects don't assert.
8. **Locator order**: role + name → label → text → `data-testid` (text without a role only) → never CSS classes. A missing hook goes into ui-react-runlist following [SELECTORS.md](SELECTORS.md).

## Adding to a page object

- Reads (`text`, `isPresent`, `attribute`) look once and don't wait; they may throw `NoSuchElementException`, which `eventually` retries.
- Actions (`click`, `type`, `press`) wait until possible and end with `browser.slowMo()` (only pauses when `SLOW_MO` is set).
- Return values, not elements. A list is read in one `browser.script(...)` call (see `SongTable.rows()`).
- Name methods after what a person sees or does: `clickFavorite()`, `favoriteText()`, `isNotFound()`.
- Mark actions worth seeing in the report with `@Step("…")`.

## Debugging a failure

1. Open the Allure report (`make serve`): the failed case has a screenshot, the URL, the page HTML and the console.
2. Run it alone and watch: `HEADLESS=false SLOW_MO=300 make one TEST='FavoriteOwnTest#makesItPublic'`.
3. `RUN_ID=abc123` reuses names to compare with a previous run's data.
