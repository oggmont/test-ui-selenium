# Findings

Where the UI build differs from [UI-Test-Design.md](https://github.com/oggmont/design-system-runlist/blob/main/UI-Test-Design.md). The tests keep asserting the design; each case below carries `@KnownIssue("F-nn")` (JUnit tag `known-issue`, an Allure issue link). Its failure is reported as expected and doesn't fail the quality gate; the gate fails the day it passes, so the marker is removed with the fix. `fail_on_known_issues` (workflow) or `KNOWN_ISSUES=fail make summary` count them as failures; `make green` leaves them out.

**Fixed:** F-01, F-02 and F-04 to F-07 were found by the UI suites and fixed in the UI: focus after an empty Login, the *Log in to favorite* dialog left open over Login, the account button's accessible name, avatar contrast, focus after closing a dialog, and a reload loop after a deploy. Their markers and sections are gone; the IDs aren't reused. **Open:** F-03 only.

| ID | Case | Area | How the test fails |
|---|---|---|---|
| [F-03](#f-03-a-rename-under-an-open-edit-dialog-isnt-detected) | UT-EDIT-01-P1 | Edit details (design vs. API) | no "changed while you were editing" message; the save goes through |

<a id="F-03"></a>

## F-03 A rename under an open Edit dialog isn't detected

**Design** (UT-EDIT-01-P1): with `Edit details` open, the playlist is renamed through the API (`rename(P, "Renamed {run}")`, a `PATCH`); `Save` then shows `This playlist changed while you were editing. Check the details and save again.`, reloads the name and waits for a change.

**Build:** `Save` succeeds and silently overwrites the other rename (a lost update).

**Why: the two designs disagree.** The UI sends `PATCH` with `If-Match` and handles `412` as designed, but per API-Design.md § Versions `playlist.version` changes only with the track list, so a rename doesn't change it and the `If-Match` still matches.

**Proposed fix** (a decision for design-system-runlist): either the API raises `version` on detail changes too (the case then passes as written), or the case arranges the stale state with `touch(P)` and drops "Name now `Renamed {run}`".

**Reproduce:** `make one TEST='EditDetailsTest#changedMeanwhile'`.

## Not findings: the design's own "today" expectations

The design already records two build behaviors as today's expectation, and the tests assert them as written: the nginx rate-limit text `Request failed with status 429` (UT-AUTH-01-L1, Q-UT-01) and the load error for `/playlists/abc` (UT-PL-02-N4, Q-UT-02).
