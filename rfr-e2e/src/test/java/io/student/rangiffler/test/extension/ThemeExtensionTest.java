package io.student.rangiffler.test.extension;

import com.microsoft.playwright.Page;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.ColorTheme;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.extension.ProbeTargetCondition;
import io.student.rangiffler.jupiter.extension.ThemeExtension;
import io.student.rangiffler.session.GuestSession;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.platform.engine.TestExecutionResult;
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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

  @Test
  @DisplayName("@Theme of the test applies to the context of a @Session on its first page")
  void themeShouldApplyToSessionContext() {
    Map<String, String> facts = facts(run(ThemeSessionProbe.class));

    assertAll("A @Session of a @Theme(DARK) test does not see a dark app",
        () -> assertEquals("dark", facts.get("sessionHtmlClass"), "class of <html> in the session"),
        () -> assertEquals("true", facts.get("sessionPrefersDark"), "prefers-color-scheme: dark in the session"),
        () -> assertEquals("dark", facts.get("sessionMuiMode"), "localStorage mui-mode in the session"));
  }

  @Test
  @DisplayName("@Theme of the enclosing class reaches a @Nested test declared in its superclass, with the same ColorTheme parameter")
  void enclosingClassThemeShouldReachNestedTest() {
    Map<String, String> facts = facts(run(ThemeEnclosingProbe.class));

    assertAll("A @Nested test in a @Theme(DARK) class does not see a dark app",
        () -> assertEquals("dark", facts.get("htmlClass"), "class of <html>"),
        () -> assertEquals("dark", facts.get("muiMode"), "localStorage mui-mode"),
        () -> assertEquals("DARK", facts.get("themeParameter"), "ColorTheme parameter"));
  }

  @Test
  @DisplayName("@Theme of a @Nested class beats @Theme of its enclosing class")
  void nestedClassThemeShouldBeatEnclosingClassTheme() {
    Map<String, String> facts = facts(run(ThemeNestedOverEnclosingProbe.class));

    assertAll("A @Theme(LIGHT) @Nested class in a @Theme(DARK) class does not see a light app",
        () -> assertEquals("light", facts.get("htmlClass"), "class of <html>"),
        () -> assertEquals("light", facts.get("muiMode"), "localStorage mui-mode"),
        () -> assertEquals("LIGHT", facts.get("themeParameter"), "ColorTheme parameter"));
  }

  @Test
  @DisplayName("@Theme on a superclass reaches the tests of its subclass")
  void superclassThemeShouldReachSubclass() {
    Map<String, String> facts = facts(run(ThemeInheritedProbe.class));

    assertAll("A test in a subclass of a @Theme(DARK) class does not see a dark app",
        () -> assertEquals("dark", facts.get("htmlClass"), "class of <html>"),
        () -> assertEquals("dark", facts.get("muiMode"), "localStorage mui-mode"),
        () -> assertEquals("DARK", facts.get("themeParameter"), "ColorTheme parameter"));
  }

  @Test
  @DisplayName("The theme of a test does not reach the next test in the same browser")
  void themeShouldNotOutliveItsTest() {
    EngineExecutionResults results = execute(ThemeNextTestProbe.class);
    results.testEvents().assertStatistics(stats -> stats.started(2).succeeded(2));
    Map<String, String> facts = facts(results);

    assertAll("A test without @Theme after a @Theme(DARK) test does not see a light app",
        () -> assertEquals("dark", facts.get("firstHtmlClass"), "class of <html> in the first test"),
        () -> assertEquals("light", facts.get("nextHtmlClass"), "class of <html> in the next test"),
        () -> assertEquals("false", facts.get("nextPrefersDark"), "prefers-color-scheme: dark in the next test"),
        () -> assertEquals("light", facts.get("nextMuiMode"), "localStorage mui-mode in the next test"));
  }

  @Test
  @DisplayName("A ColorTheme parameter outside a test method is not resolved by ThemeExtension")
  void colorThemeOutsideTestMethodShouldNotBeResolved() {
    Throwable failure = execute(ThemeParameterInBeforeAllProbe.class).containerEvents().failed().stream()
        .map(event -> event.getRequiredPayload(TestExecutionResult.class))
        .flatMap(result -> result.getThrowable().stream())
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("probe did not fail"));

    // JUnit wraps an exception thrown by a resolver into ParameterResolutionException too; only the message tells them apart
    assertAll("ThemeExtension took a ColorTheme parameter of @BeforeAll",
        () -> assertInstanceOf(ParameterResolutionException.class, failure),
        () -> assertTrue(failure.getMessage().startsWith("No ParameterResolver registered"), failure.getMessage()));
  }

  @Test
  @DisplayName("ThemeExtension outside a @UiTest class fails instead of opening a browser nobody closes")
  void themeOutsideUiTestShouldFail() {
    assertInstanceOf(ExtensionConfigurationException.class, failure(execute(ThemeWithoutUiTestProbe.class)));
  }

  private static EngineExecutionResults run(Class<?> probe) {
    EngineExecutionResults results = execute(probe);
    results.testEvents().assertStatistics(stats -> stats.started(1).succeeded(1));
    return results;
  }

  // Playwright keeps its browser per thread: a thread of its own keeps the probe's browser apart from the caller's
  private static EngineExecutionResults execute(Class<?> probe) {
    ExecutorService thread = Executors.newSingleThreadExecutor();
    try {
      return thread.submit(() -> EngineTestKit.engine("junit-jupiter")
          .configurationParameter(ProbeTargetCondition.RUN_PROBES, "true")
          .selectors(selectClass(probe))
          .execute()).get(3, TimeUnit.MINUTES);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("interrupted while " + probe.getSimpleName() + " ran", exception);
    } catch (ExecutionException | TimeoutException exception) {
      throw new IllegalStateException(probe.getSimpleName() + " did not finish", exception);
    } finally {
      thread.shutdownNow();
    }
  }

  private static Throwable failure(EngineExecutionResults results) {
    return results.testEvents().failed().stream()
        .map(event -> event.getRequiredPayload(TestExecutionResult.class))
        .flatMap(result -> result.getThrowable().stream())
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("probe did not fail"));
  }

  private static Map<String, String> facts(EngineExecutionResults results) {
    Map<String, String> facts = new HashMap<>();
    results.allEvents().reportingEntryPublished().stream()
        .map(event -> event.getRequiredPayload(ReportEntry.class))
        .forEach(entry -> facts.putAll(entry.getKeyValuePairs()));
    return facts;
  }

  static void reportTheme(Page page, TestReporter reporter) {
    reportTheme(page, reporter, "");
  }

  static void reportTheme(Page page, TestReporter reporter, String prefix) {
    page.navigate(TestConfig.frontUrl());
    reportLoadedTheme(page, reporter, prefix);
  }

  static void reportLoadedTheme(Page page, TestReporter reporter, String prefix) {
    reporter.publishEntry(Map.of(
        key(prefix, "htmlClass"), String.valueOf(page.evaluate("document.documentElement.className")),
        key(prefix, "prefersDark"), String.valueOf(page.evaluate("matchMedia('(prefers-color-scheme: dark)').matches")),
        key(prefix, "muiMode"), String.valueOf(page.evaluate("localStorage.getItem('mui-mode')"))));
  }

  private static String key(String prefix, String fact) {
    return prefix.isEmpty() ? fact : prefix + Character.toUpperCase(fact.charAt(0)) + fact.substring(1);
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

@UiTest
@ProbeTarget
@Theme(ColorTheme.DARK)
final class ThemeSessionProbe {

  @Test
  void observe(@Session GuestSession guest, TestReporter reporter) {
    ThemeExtensionTest.reportLoadedTheme(guest.page(), reporter, "session");
  }
}

abstract class ThemeObservation {

  @Test
  void observe(Page page, TestReporter reporter, ColorTheme theme) {
    ThemeExtensionTest.reportTheme(page, reporter);
    reporter.publishEntry("themeParameter", theme.name());
  }
}

@UiTest
@ProbeTarget
@Theme(ColorTheme.DARK)
final class ThemeEnclosingProbe {

  @Nested
  class Inner extends ThemeObservation {
  }
}

@UiTest
@ProbeTarget
@Theme(ColorTheme.DARK)
final class ThemeNestedOverEnclosingProbe {

  @Nested
  @Theme(ColorTheme.LIGHT)
  class Inner extends ThemeObservation {
  }
}

@UiTest
@ProbeTarget
final class ThemeParameterInBeforeAllProbe {

  @BeforeAll
  static void setUp(ColorTheme theme) {
  }

  @Test
  void observe() {
  }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class ThemeNextTestProbe {

  @Test
  @Order(1)
  @Theme(ColorTheme.DARK)
  void first(Page page, TestReporter reporter) {
    ThemeExtensionTest.reportTheme(page, reporter, "first");
  }

  @Test
  @Order(2)
  void next(Page page, TestReporter reporter) {
    ThemeExtensionTest.reportTheme(page, reporter, "next");
  }
}

@ProbeTarget
@ExtendWith(ThemeExtension.class)
final class ThemeWithoutUiTestProbe {

  @Test
  void observe() {
  }
}

@Theme(ColorTheme.DARK)
abstract class ThemeDarkObservation extends ThemeObservation {
}

@UiTest
@ProbeTarget
final class ThemeInheritedProbe extends ThemeDarkObservation {
}
