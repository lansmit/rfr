package io.student.rangiffler.test.extension;

import com.microsoft.playwright.Page;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.ColorTheme;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.extension.ProbeTargetCondition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@DisplayName("ThemeExtension")
class ThemeExtensionTest {

  @Test
  @DisplayName("@Theme(DARK) on the method turns the app dark")
  void darkThemeOnMethodShouldTurnAppDark() {
    Map<String, String> facts = facts(run(ThemeDarkOnMethodProbe.class));

    assertAll("A test with @Theme(DARK) on the method does not see a dark app",
        () -> assertEquals("dark", facts.get("htmlClass"), "class of <html>"),
        () -> assertEquals("true", facts.get("prefersDark"), "prefers-color-scheme: dark"),
        () -> assertEquals("dark", facts.get("muiMode"), "localStorage mui-mode"));
  }

  @Test
  @DisplayName("@Theme on the method beats @Theme on the class")
  void methodThemeShouldBeatClassTheme() {
    Map<String, String> facts = facts(run(ThemeMethodOverClassProbe.class));

    assertAll("A test with @Theme(LIGHT) on the method in a @Theme(DARK) class does not see a light app",
        () -> assertEquals("light", facts.get("htmlClass"), "class of <html>"),
        () -> assertEquals("false", facts.get("prefersDark"), "prefers-color-scheme: dark"),
        () -> assertEquals("light", facts.get("muiMode"), "localStorage mui-mode"));
  }

  @Test
  @DisplayName("Without @Theme the app is light")
  void withoutThemeAppShouldBeLight() {
    Map<String, String> facts = facts(run(ThemeDefaultProbe.class));

    assertAll("A test without @Theme does not see a light app",
        () -> assertEquals("light", facts.get("htmlClass"), "class of <html>"),
        () -> assertEquals("false", facts.get("prefersDark"), "prefers-color-scheme: dark"));
  }

  @Test
  @DisplayName("The theme is set on the first loaded page before React renders it")
  void themeShouldBeSetBeforeFirstRender() {
    Map<String, String> facts = facts(run(ThemeOnFirstPageProbe.class));

    assertEquals("dark", facts.get("htmlClassAtDomContentLoaded"),
        "class of <html> when the first page fired DOMContentLoaded");
  }

  // Playwright keeps its browser per thread: a thread of its own keeps the probe's browser apart from the caller's
  private static EngineExecutionResults run(Class<?> probe) {
    ExecutorService thread = Executors.newSingleThreadExecutor();
    try {
      EngineExecutionResults results = thread.submit(() -> EngineTestKit.engine("junit-jupiter")
          .configurationParameter(ProbeTargetCondition.RUN_PROBES, "true")
          .selectors(selectClass(probe))
          .execute()).get(3, TimeUnit.MINUTES);
      results.testEvents().assertStatistics(stats -> stats.started(1).succeeded(1));
      return results;
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("interrupted while " + probe.getSimpleName() + " ran", exception);
    } catch (ExecutionException | TimeoutException exception) {
      throw new IllegalStateException(probe.getSimpleName() + " did not finish", exception);
    } finally {
      thread.shutdownNow();
    }
  }

  private static Map<String, String> facts(EngineExecutionResults results) {
    Map<String, String> facts = new HashMap<>();
    results.allEvents().reportingEntryPublished().stream()
        .map(event -> event.getRequiredPayload(ReportEntry.class))
        .forEach(entry -> facts.putAll(entry.getKeyValuePairs()));
    return facts;
  }

  static void reportTheme(Page page, TestReporter reporter) {
    page.navigate(TestConfig.frontUrl());
    reporter.publishEntry(Map.of(
        "htmlClass", String.valueOf(page.evaluate("document.documentElement.className")),
        "prefersDark", String.valueOf(page.evaluate("matchMedia('(prefers-color-scheme: dark)').matches")),
        "muiMode", String.valueOf(page.evaluate("localStorage.getItem('mui-mode')"))));
  }
}

@UiTest
@ProbeTarget
final class ThemeDarkOnMethodProbe {

  @Test
  @Theme(ColorTheme.DARK)
  void observe(Page page, TestReporter reporter) {
    ThemeExtensionTest.reportTheme(page, reporter);
  }
}

@UiTest
@ProbeTarget
@Theme(ColorTheme.DARK)
final class ThemeMethodOverClassProbe {

  @Test
  @Theme(ColorTheme.LIGHT)
  void observe(Page page, TestReporter reporter) {
    ThemeExtensionTest.reportTheme(page, reporter);
  }
}

@UiTest
@ProbeTarget
final class ThemeDefaultProbe {

  @Test
  void observe(Page page, TestReporter reporter) {
    ThemeExtensionTest.reportTheme(page, reporter);
  }
}

@UiTest
@ProbeTarget
final class ThemeOnFirstPageProbe {

  @Test
  @Theme(ColorTheme.DARK)
  void observe(Page page, TestReporter reporter) {
    page.addInitScript("document.addEventListener('DOMContentLoaded', () => "
        + "window.htmlClassAtDomContentLoaded = document.documentElement.className)");
    page.navigate(TestConfig.frontUrl());
    reporter.publishEntry("htmlClassAtDomContentLoaded",
        String.valueOf(page.evaluate("window.htmlClassAtDomContentLoaded")));
  }
}
