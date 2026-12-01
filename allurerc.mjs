// Allure 3 report configuration. Used by `./mvnw allure:report` / `allure:serve` (the allure-maven
// plugin provisions Node.js and Allure itself) and by `npx allure generate` in CI.
// Docs: https://github.com/allure-framework/allure3#configuration

/** True when the result carries the JUnit tag (Allure label "tag") `tag`. */
const hasTag = (data, tag) => {
  const labels = data.labels ?? [];
  if (Array.isArray(labels)) {
    return labels.some((l) => l.name === "tag" && l.value === tag);
  }
  const value = labels.tag;
  return Array.isArray(value) ? value.includes(tag) : value === tag;
};

export default {
  name: "Runlist UI tests (Selenium, dev)",
  output: "./target/allure-report",
  // the JUnit unique id and thread are noise in the report
  hideLabels: ["junit.platform.uniqueid", "thread", "host", /^_/],
  categories: [
    {
      // @KnownIssue: the API differs from the design; each one is described in docs/FINDINGS.md
      name: "Known UI differences (docs/FINDINGS.md)",
      matchers: [(data) => data.status === "failed" && hasTag(data, "known-issue")],
      groupBy: [{ label: "epic" }],
      groupByMessage: false,
      expand: true,
    },
    {
      name: "Product errors",
      matchers: { statuses: ["failed"] },
      groupBy: [{ label: "epic" }, "severity"],
      expand: true,
    },
    {
      name: "Test errors",
      matchers: { statuses: ["broken"] },
      groupBy: [{ label: "epic" }],
    },
  ],
  plugins: {
    awesome: {
      options: {
        reportLanguage: "en",
        singleFile: true,
        groupBy: ["epic", "feature", "story"],
      },
    },
  },
};
