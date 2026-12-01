#!/usr/bin/env bash
# The GitHub workflow's steps, run on this machine against the local dev stack (started here if it
# isn't running). Never anything but dev.
#
#   scripts/pipeline.sh                               everything but the opt-in groups
#   TEST_GROUPS=p1 scripts/pipeline.sh                a selection (JUnit tag expression)
#   TEST_EXCLUDED_GROUPS= PRODIMAGE=true scripts/pipeline.sh   the opt-in groups too
#   KNOWN_ISSUES=fail scripts/pipeline.sh             the known UI differences fail the run
#   PARALLELISM=3 (default)                           Chrome windows in parallel
set -euo pipefail
cd "$(dirname "$0")/.."

TEST_GROUPS="${TEST_GROUPS:-}"
TEST_EXCLUDED_GROUPS="${TEST_EXCLUDED_GROUPS-prodimage | seed}"
PARALLELISM="${PARALLELISM:-3}"
export JAVA_HOME="${JAVA_HOME:-$(scripts/find-java.sh)}"
MVN=(./mvnw -B -ntp)

step() { printf '\n\033[1;35m▶ %s\033[0m\n' "$*"; }

step "1/5 Static checks: compile, framework rules, design coverage"
"${MVN[@]}" clean test -Dgroups=framework
if python3 scripts/coverage.py >/dev/null; then echo "Every design case has a test."
else python3 scripts/coverage.py || true; echo "Design coverage incomplete (or design not found): see above"; fi

step "2/5 Dev stack"
if [[ "${PRODIMAGE:-false}" == true ]]; then scripts/dev-stack.sh up-prod; else scripts/dev-stack.sh up; fi

step "3/5 UI tests (Selenium, Chrome headless, ${PARALLELISM} in parallel; groups='${TEST_GROUPS}', excluded='${TEST_EXCLUDED_GROUPS}')"
# A failing test must not stop the report: the quality gate below decides.
"${MVN[@]}" clean test -Dgroups="$TEST_GROUPS" -DexcludedGroups="$TEST_EXCLUDED_GROUPS" \
  -Dparallelism="$PARALLELISM" -Dmaven.test.failure.ignore=true

step "4/5 Allure report"
"${MVN[@]}" allure:report || echo "Allure report skipped"
echo "Report: file://$PWD/target/site/allure-maven-plugin/index.html  (or: make serve)"

step "5/5 Summary and quality gate"
python3 scripts/results-summary.py target/allure-results
