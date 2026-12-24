import { fileURLToPath } from "node:url";

const issueLinks = {
  github: {
    urlTemplate: "https://github.com/lansmit/rfr/issues/%s",
    nameTemplate: "#%s",
  },
};

export default {
  plugins: {
    awesome: {
      options: {
        singleFile: false,
      },
    },
    failures: {
      import: fileURLToPath(new URL("failures-plugin.mjs", import.meta.url)),
      options: {
        results: fileURLToPath(new URL("build/allure-results", import.meta.url)),
        issueLinks,
      },
    },
  },
  categories: [
    {
      name: "visual",
      matchers: {
        statuses: ["failed"],
        trace: /io\.student\.rangiffler\.visual\.ScreenshotMismatchError/,
      },
    },
    {
      name: "stand",
      matchers: {
        statuses: ["failed", "broken"],
        trace: /net::ERR_|ECONNREFUSED|Connection refused|CommunicationsException|CannotGetJdbcConnectionException/,
      },
    },
  ],
  resolutions: {
    knownIssuesPath: fileURLToPath(new URL("build/known-issues.json", import.meta.url)),
    links: issueLinks,
    rules: [
      {
        resolution: "issue",
        issue: { id: "10", type: "github" },
        testCaseId: [
          "[engine:junit-jupiter]/[class:io.student.rangiffler.test.travels.PhotoDeleteTest]/[method:deletedPhotoShouldDisappearAfterReload(com.microsoft.playwright.Page, io.student.rangiffler.model.TestUser)]",
        ],
        messageRegexp: "^Feed does not show exactly the photos",
        comment: "deletePhoto in rfr-api is a mock: the deleted photo stays in the feed after reload",
      },
    ],
  },
};
