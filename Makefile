# Runlist UI tests (Java, JUnit, Selenium, Chrome). `make help` lists the commands; docs/RUNNING.md explains them.
# Java targets find a JDK 21+ themselves (scripts/find-java.sh); the dev stack needs Docker.
SHELL := /bin/bash
JAVA_HOME := $(shell scripts/find-java.sh)
export JAVA_HOME
MVNW := ./mvnw -B -ntp
REPORT := target/site/allure-maven-plugin/index.html
P ?= 3

.DEFAULT_GOAL := help
.PHONY: help env stack-up stack-up-prod stack-status stack-down sweep kill-browsers \
        test test-headed smoke regression full green area one tags framework \
        report serve open summary coverage pipeline act act-list clean

help: ## List the commands
	@grep -E '^[a-z-]+:.*##' $(MAKEFILE_LIST) | awk -F':.*## ' '{printf "  \033[36m%-14s\033[0m %s\n", $$1, $$2}'

env: ## Create .env, taking the admin credentials from ../restapi-spring-runlist/.env
	@test ! -f .env || { echo ".env already exists"; exit 1; }
	@{ echo "# Local settings (git-ignored). See .env.example."; \
	   grep -E '^(UI_URL|API_URL|PROD_IMAGE_URL|HEADLESS)=' .env.example; \
	   grep -E '^APP_ADMIN_(USERNAME|PASSWORD)=' ../restapi-spring-runlist/.env 2>/dev/null || grep -E '^APP_ADMIN_' .env.example; } > .env
	@chmod 600 .env && echo "Created .env (admin password copied, not shown)."

# ---- dev stack ---------------------------------------------------------------------------------
stack-up: ## Start the dev stack (DB + API + UI in Docker), or reuse what is running
	scripts/dev-stack.sh up

stack-up-prod: ## Also start the UI's production image on :8082 (prodimage cases)
	scripts/dev-stack.sh up-prod

stack-status: ## Show the containers and what answers
	scripts/dev-stack.sh status

stack-down: ## Stop the dev stack (keeps the data)
	scripts/dev-stack.sh down

kill-browsers: ## After a killed run: stop leftover test Chromes (chromedriver-launched only, never your own Chrome)
	-pkill -f -- '--allow-pre-commit-input' ; pkill -x chromedriver ; true

sweep: ## Delete leftover test users (t<6 hex>.*) of interrupted runs (dev DB only)
	scripts/dev-stack.sh sweep

# ---- tests (Chrome; headless unless HEADLESS=false) ---------------------------------------------
test: ## Everything but the opt-in groups (prodimage, seed): the default run
	$(MVNW) clean test -Dparallelism=$(P)

test-headed: ## The same in visible Chrome windows (watch it run; SLOW_MO=300 slows the actions)
	HEADLESS=false $(MVNW) clean test -Dparallelism=$(P)

smoke: ## p1: the happy path of every flow
	$(MVNW) clean test -Dgroups=p1 -Dparallelism=$(P)

regression: ## p1 + p2: every UI build
	$(MVNW) clean test -Dgroups='p1 | p2' -Dparallelism=$(P)

full: ## Everything, the opt-in groups too (needs make stack-up-prod and APP_ADMIN_PASSWORD)
	$(MVNW) clean test -DexcludedGroups= -Dparallelism=$(P)

green: ## Everything except the opt-in groups and the known UI differences (docs/FINDINGS.md)
	$(MVNW) clean test -DexcludedGroups='prodimage | seed | known-issue' -Dparallelism=$(P)

area: ## One area: make area AREA=auth (auth sign nav home song add cre disc pl edit fav prof roles resp a11y x)
	$(MVNW) clean test -Dgroups=$(AREA) -Dparallelism=$(P)

one: ## One test class or method: make one TEST=LoginTest (or 'LoginTest#wrongPassword'); add HEADLESS=false to watch
	$(MVNW) clean test -Dtest='$(TEST)' -DexcludedGroups= -Dsurefire.failIfNoSpecifiedTests=false

tags: ## A JUnit tag expression: make tags TAGS='intercept | mock' (phone, tablet, collab, known-issue…)
	$(MVNW) clean test -Dgroups='$(TAGS)' -Dparallelism=$(P)

framework: ## The framework's own checks (architecture, tags vs. IDs, dev-only guard): no stack needed
	$(MVNW) clean test -Dgroups=framework

# ---- reports -----------------------------------------------------------------------------------
report: ## Build the Allure 3 report from the last run (target/site/allure-maven-plugin)
	$(MVNW) allure:report
	@echo "Open: $(REPORT)"

serve: ## Build the Allure report and open it in a browser
	$(MVNW) allure:serve

open: ## Open the last built report
	open $(REPORT) 2>/dev/null || xdg-open $(REPORT)

summary: ## Markdown summary of the last run + quality gate
	python3 scripts/results-summary.py target/allure-results

coverage: ## Map every design case to its test (docs/COVERAGE.md)
	python3 scripts/coverage.py --write docs/COVERAGE.md

# ---- pipeline ----------------------------------------------------------------------------------
pipeline: ## Run the CI pipeline locally: checks, stack, tests, report, summary + gate
	scripts/pipeline.sh

act: ## Run the GitHub workflow itself locally with act (stack must be up); results land in target/
	act workflow_dispatch -W .github/workflows/ui-tests.yml \
	  --input groups="$(GROUPS_INPUT)" --input parallelism=2 \
	  --network music-db_default --env-file .env --bind

act-list: ## Show the workflow's jobs as act sees them
	act workflow_dispatch -W .github/workflows/ui-tests.yml -l

clean: ## Delete build output and reports
	$(MVNW) clean
