import { readdir, readFile, writeFile } from "node:fs/promises";
import { join, relative } from "node:path";

const FAILED_STATUSES = new Set(["failed", "broken"]);
const UNCATEGORIZED = "Uncategorized";
const HEADLINE_LENGTH = 120;
const DEFAULT_CATEGORY_IDS = new Set(["_product_errors_default_category", "_test_errors_default_category"]);

export default class FailuresPlugin {
  #results;
  #issueLinks;

  constructor(options = {}) {
    if (!options.results) {
      throw new Error("Failures plugin needs the results option with the allure-results directory");
    }
    this.#results = options.results;
    this.#issueLinks = options.issueLinks ?? {};
  }

  async done(context, store) {
    const containersByTest = await containers(this.#results);
    const link = (fileName) => `[${fileName}](${relative(context.output, join(this.#results, fileName))})`;
    const tests = await store.allTestResults();
    const failures = tests.filter((test) => FAILED_STATUSES.has(test.status));
    const categories = (context.categories ?? []).filter((rule) => !DEFAULT_CATEGORY_IDS.has(rule.id));

    const knownIssues = new Map();
    const failuresByCategory = new Map(categories.map((rule) => [rule.name, []]));
    failuresByCategory.set(UNCATEGORIZED, []);
    let newFailures = 0;
    for (const test of failures) {
      const issue = test.resolution === "issue" ? await store.resolutionIssueByTestResultId(test.id) : undefined;
      if (issue) {
        if (!knownIssues.has(issue.id)) {
          knownIssues.set(issue.id, { issue, tests: [] });
        }
        knownIssues.get(issue.id).tests.push(test);
      } else {
        failuresByCategory.get(category(categories, test)).push(test);
        newFailures++;
      }
    }

    const globalErrors = await globals(this.#results);
    const header = [`# New failures: ${newFailures} of ${tests.length}`];
    if (knownIssues.size > 0) {
      header.push(`known issues: ${failures.length - newFailures}`);
    }
    if (globalErrors.length > 0) {
      header.push(`global errors: ${globalErrors.length}`);
    }
    const lines = [header.join(", "), "", `Results: ${this.#results}`];
    let number = 0;

    if (knownIssues.size > 0) {
      lines.push("", `## Known issues (${failures.length - newFailures})`);
      for (const { issue, tests: issueFailures } of knownIssues.values()) {
        const template = this.#issueLinks[issue.type];
        const name = template?.nameTemplate ? template.nameTemplate.replace("%s", issue.id) : `${issue.type} ${issue.id}`;
        lines.push("", `### ${[name, issue.comment].filter(Boolean).join(" ")} (${issueFailures.length})`, "");
        if (template) {
          lines.push(`- issue: ${template.urlTemplate.replace("%s", encodeURIComponent(issue.id))}`, "");
        }
        for (const test of issueFailures) {
          number++;
          lines.push(...(await testLines(number, test, link, containersByTest, store)));
        }
      }
    }

    for (const [name, categoryFailures] of failuresByCategory) {
      if (categoryFailures.length === 0) {
        continue;
      }
      lines.push("", `## ${name} (${categoryFailures.length})`);
      for (const [title, groupFailures] of groupBy(categoryFailures, (test) => headline(test.error?.message))) {
        lines.push("", `### ${title} (${groupFailures.length})`, "");
        for (const test of groupFailures) {
          number++;
          lines.push(...(await testLines(number, test, link, containersByTest, store)));
        }
      }
    }

    if (globalErrors.length > 0) {
      lines.push("", `## Global errors (${globalErrors.length})`, "");
      for (const globalError of globalErrors) {
        lines.push(`- ${headline(globalError.message)}`, `  - globals: ${link(globalError.fileName)}`);
      }
    }

    // addFile would put the file into its own subdirectory, and with two directories in the report root
    // Allure no longer lifts the awesome report into the root
    await writeFile(join(context.output, "failures.md"), `${lines.join("\n")}\n`);
  }
}

async function testLines(number, test, link, containersByTest, store) {
  const lines = [`${number}. ${test.fullName ?? test.name} (${test.status})`];
  const resultFile = test.sourceMetadata?.metadata?.originalFileName;
  if (resultFile) {
    lines.push(`   - result: ${link(resultFile)}`);
    for (const container of containersByTest.get(uuid(resultFile)) ?? []) {
      const fixtures = container.fixtures.map((fixture) => `${fixture.name} (${fixture.status})`).join(", ");
      lines.push(`   - fixtures: ${link(container.fileName)}: ${fixtures}`);
    }
  }
  for (const retry of await store.retriesByTr(test)) {
    const retryFile = retry.sourceMetadata?.metadata?.originalFileName;
    lines.push(`   - retry (${retry.status}): ${retryFile ? link(retryFile) : "no file"}`);
  }
  return lines;
}

function category(categories, test) {
  const data = {
    status: test.status,
    labels: test.labels ?? [],
    message: test.error?.message,
    trace: test.error?.trace,
    flaky: test.flaky,
    transition: test.transition,
    environment: test.environment,
  };
  const matched = categories.find((rule) => rule.matchers.some((matcher) => matches(matcher, data)));
  return matched?.name ?? UNCATEGORIZED;
}

function matches(matcher, data) {
  if (typeof matcher === "function") {
    return matcher(data);
  }
  if (matcher.statuses && !matcher.statuses.includes(data.status)) {
    return false;
  }
  if (matcher.flaky !== undefined && matcher.flaky !== data.flaky) {
    return false;
  }
  if (matcher.labels) {
    for (const [labelName, expected] of Object.entries(matcher.labels)) {
      const values = data.labels.filter((label) => label.name === labelName).map((label) => label.value ?? "");
      if (!values.some((value) => regExp(expected).test(value))) {
        return false;
      }
    }
  }
  if (matcher.message !== undefined && !regExp(matcher.message).test(data.message ?? "")) {
    return false;
  }
  if (matcher.trace !== undefined && !regExp(matcher.trace).test(data.trace ?? "")) {
    return false;
  }
  if (matcher.transitions && !matcher.transitions.includes(data.transition)) {
    return false;
  }
  if (matcher.environments && !matcher.environments.includes(data.environment ?? "<Empty>")) {
    return false;
  }
  return true;
}

async function containers(results) {
  const containersByTest = new Map();
  const fileNames = (await readdir(results)).filter((fileName) => fileName.endsWith("-container.json"));
  for (const fileName of fileNames) {
    const container = JSON.parse(await readFile(join(results, fileName), "utf8"));
    const fixtures = [...(container.befores ?? []), ...(container.afters ?? [])];
    if (fixtures.length === 0) {
      continue;
    }
    for (const child of container.children ?? []) {
      if (!containersByTest.has(child)) {
        containersByTest.set(child, []);
      }
      containersByTest.get(child).push({ fileName, fixtures });
    }
  }
  return containersByTest;
}

async function globals(results) {
  const globalErrors = [];
  const fileNames = (await readdir(results)).filter((fileName) => fileName.endsWith("-globals.json"));
  for (const fileName of fileNames) {
    const content = JSON.parse(await readFile(join(results, fileName), "utf8"));
    for (const error of content.errors ?? []) {
      globalErrors.push({ fileName, message: error.message });
    }
  }
  return globalErrors;
}

function uuid(resultFile) {
  return resultFile.replace(/-result\.json$/, "");
}

function groupBy(items, key) {
  const groups = new Map();
  for (const item of items) {
    const value = key(item);
    if (!groups.has(value)) {
      groups.set(value, []);
    }
    groups.get(value).push(item);
  }
  return groups;
}

function headline(message) {
  if (!message) {
    return "No message";
  }
  const line = cause(message).trim();
  const shortened = line.replace(/(?:\/[^\s/:'"]+){3,}/g, (path) => path.split("/").slice(-2).join("/"));
  return shortened.length > HEADLINE_LENGTH ? `${shortened.slice(0, HEADLINE_LENGTH - 1)}…` : shortened;
}

function cause(message) {
  const playwright = message.match(/^Error \{\s*message='(.*)$/m);
  if (playwright) {
    return playwright[1];
  }
  const springJdbc = message.match(/; SQL \[[\s\S]*\]; (.*)$/);
  if (springJdbc) {
    return springJdbc[1];
  }
  return message.split("\n")[0];
}

function regExp(value) {
  return value instanceof RegExp ? value : new RegExp(value);
}
