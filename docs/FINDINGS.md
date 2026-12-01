# Findings

Where the UI build differs from [UI-Test-Design.md](https://github.com/oggmont/design-system-runlist/blob/main/UI-Test-Design.md). The tests keep asserting the design; each case below carries `@KnownIssue("F-nn")` (JUnit tag `known-issue`, an Allure issue link). Its failure is reported as expected and doesn't fail the quality gate; the gate fails the day it passes, so the marker is removed with the fix. `fail_on_known_issues` (workflow) or `KNOWN_ISSUES=fail make summary` count them as failures; `make green` leaves them out.

All were reproduced by this suite against ui-react-runlist `main` (`62521a9`, the build in prod) on the dev stack, Chrome 158, on 2026-12-01. The same differences were found independently by the TestCafe suite.

| ID | Case | Area | How the test fails |
|---|---|---|---|
| [F-01](#f-01-login-doesnt-focus-the-first-empty-field) | UT-AUTH-01-E1 | Login | focus stays on `Log in` |
| [F-02](#f-02-log-in-to-favorite-stays-open-on-the-login-page) | UT-PL-03-U2 | Playlist page, signed out | the login form can't be used (`element not interactable`) |
| [F-03](#f-03-a-rename-under-an-open-edit-dialog-isnt-detected) | UT-EDIT-01-P1 | Edit details (design vs. API) | no "changed while you were editing" message; the save goes through |
| [F-04](#f-04-the-account-menu-buttons-name-doesnt-contain-its-visible-text) | UT-A11Y-01-H1, every signed-in screen | Header, accessibility | axe `label-content-name-mismatch` (serious) |
| [F-05](#f-05-some-avatar-colors-fail-contrast) | UT-A11Y-01-H1 (depends on the usernames) | Avatars, accessibility | axe `color-contrast` (serious) on avatars |
| [F-06](#f-06-closing-a-dialog-doesnt-return-focus-to-what-opened-it) | UT-A11Y-01-H3 | Dialogs, accessibility | after Esc focus is on `<body>`, not `New playlist` |

## F-01 Login doesn't focus the first empty field

**Design** (UT-AUTH-01-E1): submitting the empty Login form shows `Enter your username or email.` and `Enter your password.`, **and focus is on `Username or email`**.

**Build:** the messages appear; focus stays on the `Log in` button.

**Why:** `src/pages/LoginPage.jsx`, `handleSubmit`, sets the errors and, in the same tick, looks for `[aria-invalid="true"]`. React hasn't re-rendered yet, so nothing matches. Sign up does it right (`requestAnimationFrame(() => form.querySelector('[aria-invalid="true"]')?.focus())`) and UT-SIGN-01-E1 passes.

**Proposed fix** (ui-react-runlist): defer the focus to after the render, as `SignupPage` does, and add a unit test that expects `Username or email` to have focus after an empty submit.

**Reproduce:** `make one TEST='LoginTest#bothEmpty'`.

## F-02 "Log in to favorite" stays open on the Login page

**Design** (UT-PL-03-U2): signed out on a public playlist, `Favorite` opens *Log in to favorite playlists*; `Log in` goes to Login, and after logging in the person is back on the playlist.

**Build:** `Log in` navigates to `/login`, but the dialog stays open on top of the form, and its overlay blocks it: the test can't type into the form (`element not interactable`), and neither can a person.

**Why:** the dialog's state lives in `FavoritesProvider`, which wraps every route (`RootLayout`), so it survives the navigation; the dialog's `Sign up` / `Log in` are plain links that don't close it.

**Proposed fix:** close the dialog when either link is used (call `onOpenChange(false)` in their `onClick`), or close it in `FavoritesProvider` when the location changes. A component test: open the dialog, click `Log in`, expect no `dialog`.

**Reproduce:** `make one TEST='SignedOutViewTest#logInComesBackHere'`.

## F-03 A rename under an open Edit dialog isn't detected

**Design** (UT-EDIT-01-P1): with `Edit details` open, the playlist is renamed through the API (`rename(P, "Renamed {run}")`, a `PATCH`); `Save` then shows `This playlist changed while you were editing. Check the details and save again.`, reloads the name and waits for a change.

**Build:** `Save` succeeds and silently overwrites the other rename (a lost update).

**Why: the two designs disagree.** The UI sends `PATCH` with `If-Match` and handles `412` as designed, but per API-Design.md § Versions `playlist.version` changes only with the track list, so a rename doesn't change it and the `If-Match` still matches.

**Proposed fix** (a decision for design-system-runlist): either the API raises `version` on detail changes too (the case then passes as written), or the case arranges the stale state with `touch(P)` and drops "Name now `Renamed {run}`".

**Reproduce:** `make one TEST='EditDetailsTest#changedMeanwhile'`.

## F-04 The Account menu button's name doesn't contain its visible text

**Design** (UT-A11Y-01-H1, WCAG 2.2 AA): no `serious` or `critical` axe violations on any screen.

**Build:** on every signed-in screen axe reports `label-content-name-mismatch` (serious, WCAG 2.5.3 *Label in Name*) for the header's account button: it shows the initials ("SL") but is named "Account menu". A speech-input user who says "click SL" can't reach it.

**Where:** `src/app/layout/Header.jsx`: `<button aria-label="Account menu">` around the `aria-hidden` `<Avatar>`.

**Proposed fix:** a name that contains the visible text, keeping "Account menu" first so the design's locator still matches, e.g. ``aria-label={`Account menu, ${initials}`}``. Update UI-Test-Design.md §7 in the same change.

**Reproduce:** `make one TEST='AccessibilitySmokeTest#noSeriousViolationsSignedIn'`.

## F-05 Some avatar colors fail contrast

**Build:** axe reports `color-contrast` (serious) for avatars on some runs and not others: the background comes from `avatarColor(username)` (`src/lib/cover.js`), and white initials on some of those colors are below 4.5:1. Each run has new usernames, so whether it shows depends on the run.

**In the tests:** it appears in the signed-in screen variants of UT-A11Y-01-H1, which F-04 already marks. In the dialog variants, axe's avatar `color-contrast` findings are **attached to the report but not failed** (`Axe.seriousViolations(…, exceptAvatarContrast = true)`), because a case that fails by chance would make the gate unreliable. Every other violation still fails them.

**Proposed fix:** pick avatar colors from a palette checked for 4.5:1 against white (or choose the text color per background), with a unit test over the palette. Then drop the exception in the dialog variants.

## F-06 Closing a dialog doesn't return focus to what opened it

**Design** (UT-A11Y-01-H3, Design-System.md § Dialog): open `New playlist` from the keyboard, Tab 10 times (focus stays in the dialog), Esc → **focus is back on `New playlist`**.

**Build:** the focus trap works, but after Esc focus is on `<body>`: a keyboard or screen-reader user loses their place.

**Why:** the app's dialogs (`src/components/Modal.jsx`) are opened from state without a Radix `Dialog.Trigger`; on close Radix focuses `triggerRef.current`, which is empty.

**Proposed fix:** in `Modal` and `ConfirmDialog`, remember `document.activeElement` on open and focus it in `onCloseAutoFocus`, or render the openers as `Dialog.Trigger`. A component test: focus the opener, open, Esc, expect the opener focused.

**Reproduce:** `make one TEST='AccessibilitySmokeTest#dialogsTrapAndReturnFocus'`.

## Not findings: the design's own "today" expectations

The design already records two build behaviors as today's expectation, and the tests assert them as written: the nginx rate-limit text `Request failed with status 429` (UT-AUTH-01-L1, Q-UT-01) and the load error for `/playlists/abc` (UT-PL-02-N4, Q-UT-02).
