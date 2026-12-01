# Running the tests

## Requirements

| | |
|---|---|
| JDK 21 or newer | The Makefile finds one (`scripts/find-java.sh`: `$JAVA_HOME`, macOS `java_home`, `~/.jdks`, `PATH`). For raw Maven set `JAVA_HOME`. |
| Maven | Not needed: `./mvnw` (Maven Wrapper) downloads the pinned Maven. |
| Google Chrome | Stable. Selenium Manager downloads a matching chromedriver on the first run. `CHROME_BINARY` picks another Chrome. |
| Docker | For the dev stack. |
| Python 3 | For `scripts/coverage.py` and `scripts/results-summary.py` (standard library only). |
| Sibling repos | `db-postgresql-runlist`, `restapi-spring-runlist`, `ui-react-runlist` and `design-system-runlist` next to this repo (or `DB_REPO`, `API_REPO`, `UI_REPO`, `DESIGN`). |

## Settings

Each setting is a `-D` system property, else an environment variable, else a line of `.env` (git-ignored; `make env` creates it from [.env.example](../.env.example)), else the default.

| Setting | Default | |
|---|---|---|
| `UI_URL` | `http://localhost:5173` | The Vite dev server |
| `API_URL` | `http://localhost:8081/api/v1` | Setup and cleanup call the API directly (no nginx rate limit) |
| `PROD_IMAGE_URL` | `http://localhost:8082` | The UI's nginx image, only for `prodimage` cases |
| `HEADLESS` | `true` | `false` opens Chrome windows |
| `SLOW_MO` | `0` | Milliseconds to pause after each page action (headed demos) |
| `TIMEOUT_SECONDS` | `15` | How long a wait for the UI lasts |
| `CHROME_BINARY` | | Another Chrome executable |
| `RUN_ID` | random | The 6-hex `{run}` (only to reproduce a run's names) |
| `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD` | | The seed's admin, only for `seed` cases (read-only) |

**The dev-only guard.** `UI_URL`, `API_URL` and `PROD_IMAGE_URL` must point at `localhost`, `127.0.0.1`, `::1`, `music-ui`, `music-ui-prod`, `music-api` or `host.docker.internal`. Anything else stops the run before a browser opens. The API client and `scripts/dev-stack.sh` check again. There is no switch to turn it off.

## The dev stack

```bash
make stack-up        # DB, API and UI (Docker); reuses whatever already answers
make stack-up-prod   # also the UI's production image on :8082 (prodimage cases)
make stack-status    # containers and what answers
make stack-down      # stop (the data volume stays)
make sweep           # delete test users (t<6 hex>.*) left by an interrupted run, dev DB only
```

**macOS tip.** The UI's dev server in Docker serves hundreds of unbundled modules through a slow bind mount, and page loads can take tens of seconds. Run it natively instead; the suite accepts any server on `UI_URL`:

```bash
cd ../ui-react-runlist && docker compose stop ui && npm run dev
```

On Linux (and in CI) the Docker dev server is fast.

## Commands

`make help` lists them all.

| Command | What it does |
|---|---|
| `make test` | Everything except the opt-in groups `prodimage` and `seed` |
| `make test-headed` | The same with visible Chrome windows |
| `make smoke` / `make regression` / `make full` / `make green` | `p1` / `p1 \| p2` / everything / without known issues |
| `make area AREA=pl` | One area |
| `make tags TAGS='phone \| tablet'` | A JUnit tag expression |
| `make one TEST=CopyLinkTest` | One class (`Class#method` for one case) |
| `make framework` | The framework's own checks; no stack needed |
| `make report` / `make serve` / `make open` | Allure 3 report (the plugin provisions Node.js itself under `.allure/`) |
| `make summary` | Markdown summary + quality gate of the last run |
| `make coverage` | Regenerate [COVERAGE.md](COVERAGE.md) from the design |
| `make pipeline` | The CI steps on this machine |
| `P=4 make test` | Parallel browsers (default 3; the API's bcrypt is the ceiling) |

Raw Maven: `./mvnw -B -ntp clean test -Dgroups='p1 | p2' -DexcludedGroups='prodimage | seed' -Dparallelism=3`. Always `clean`: Allure doesn't clear `target/allure-results`.

### Opt-in groups

- `prodimage` (5 cases): `make stack-up-prod`, then `make tags TAGS=prodimage` (or `make full`). They take one lock, so they run one at a time; the rate-limit case waits out nginx's one-minute block at its end.
- `seed` (3 cases): set `APP_ADMIN_USERNAME`/`APP_ADMIN_PASSWORD` (`make env` copies them from the API repo), then `make tags TAGS=seed`. They only read.

### Known UI differences

Cases where the UI differs from the design keep asserting the design and carry `@KnownIssue("F-nn")` ([FINDINGS.md](FINDINGS.md)). They fail, and the summary lists them as expected; the gate fails only on unexpected failures, or when a known issue starts passing (remove its marker then). `KNOWN_ISSUES=fail make summary` or the workflow's `fail_on_known_issues` count them as failures.

## Results

| | |
|---|---|
| `target/site/allure-maven-plugin/index.html` | Allure report (single file): steps, and for failures a screenshot, URL, page HTML and browser console |
| `target/surefire-reports/` | JUnit XML and text |
| Console | `scripts/results-summary.py` prints totals per area and the failures |

## CI: GitHub Actions

[.github/workflows/ui-tests.yml](../.github/workflows/ui-tests.yml) runs **only when started by hand** (`workflow_dispatch`):

- GitHub: **Actions → UI tests → Run workflow**, choose the inputs, **Run**.
- CLI: `gh workflow run ui-tests.yml -f groups=p1` · `gh run watch` · `gh run download` (the `ui-test-reports` artifact).

| Input | Default | |
|---|---|---|
| `groups` | (all) | JUnit tag expression, e.g. `p1`, `p1 \| p2`, `fav` |
| `excluded_groups` | `prodimage` | `seed` runs: the stack is throwaway and gets its own admin password |
| `prodimage` | false | Builds the nginx image too; also remove `prodimage` from `excluded_groups` |
| `fail_on_known_issues` | false | Known UI differences fail the job |
| `parallelism` | 3 | Chrome browsers in parallel |
| `ui_ref`, `api_ref`, `db_ref` | `main` | Which version of each repo to test |

What the job does, all inside one `ubuntu-latest` runner: check out the tests, the DB, the API, the UI and the design; write throwaway `.env` files (random JWT secret and admin password, masked); build the API and UI images with a GitHub Actions layer cache; start the stack with `scripts/dev-stack.sh`; compile and run the framework checks and the design coverage check; run the tests in headless Chrome (pre-installed on the runner); build the Allure report and upload it (14 days); write the summary to the job page and apply the gate; `docker compose down -v` everything at the end, passed or failed.

**Never prod.** The URLs are fixed to the runner's localhost; the workflow has no secrets and no cloud credentials, and the suite refuses any other host.

**Free tier.** One job of roughly 15–30 minutes, layer and Maven caches, no paid services. Public repos run free; private repos use the monthly free minutes. Nothing runs on a schedule or on push.

**Locally with act.** `make act` runs the workflow file with [nektos/act](https://github.com/nektos/act) against the stack already running on your machine (it joins the `music-db_default` Docker network and skips the checkout/build steps). `make act-list` shows the jobs.

## Cleanup

- Each test's users are deleted right after it (`DELETE /me` cascades to playlists and favorites), passed or failed; also accounts created through the Sign up form.
- The run's fixture users are deleted after the last test.
- Each test's Chrome quits after it.
- An interrupted run (Ctrl-C, a killed JVM) can leave `t<run>.*` users: `make sweep` deletes them from the dev database. It can also leave headless Chromes behind, which make the next run's browsers fail to start (`DevToolsActivePort file doesn't exist`): `make kill-browsers` stops only the ones chromedriver launched.
- CI removes the whole stack with its volumes.
