package io.student.rangiffler.config;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.options.ColorScheme;
import com.microsoft.playwright.options.ReducedMotion;
import io.student.rangiffler.domain.ColorTheme;

public final class BrowserSettings {

  private BrowserSettings() {
  }

  public static Browser.NewContextOptions contextOptions() {
    return new Browser.NewContextOptions()
        .setViewportSize(TestConfig.viewportWidth(), TestConfig.viewportHeight())
        // keeps error messages in English on any machine (e.g. one with a Russian OS), otherwise tests checking the text fail
        .setLocale("en-US")
        .setDeviceScaleFactor(1)
        .setColorScheme(ColorScheme.LIGHT)
        .setReducedMotion(ReducedMotion.REDUCE)
        .setTimezoneId("UTC");
  }

  public static void applyTheme(BrowserContext context, ColorTheme theme) {
    context.addInitScript("localStorage.setItem('mui-mode', '" + theme.mode() + "')");
    context.onPage(page -> page.emulateMedia(new Page.EmulateMediaOptions().setColorScheme(colorScheme(theme))));
  }

  private static ColorScheme colorScheme(ColorTheme theme) {
    return switch (theme) {
      case LIGHT -> ColorScheme.LIGHT;
      case DARK -> ColorScheme.DARK;
    };
  }

  public static void applyTimeouts(BrowserContext context) {
    context.setDefaultTimeout(TestConfig.actionTimeout().toMillis());
    context.setDefaultNavigationTimeout(TestConfig.navigationTimeout().toMillis());
  }

  private static Tracing.StartOptions traceOptions() {
    return new Tracing.StartOptions()
        .setScreenshots(true)
        .setSnapshots(true)
        .setSources(true);
  }

  public static void startTracing(BrowserContext context, String title) {
    context.tracing().start(traceOptions().setTitle(title));
  }

  public static BrowserContext newContext(Browser browser, ColorTheme theme) {
    BrowserContext context = browser.newContext(contextOptions());
    applyTimeouts(context);
    applyTheme(context, theme);
    return context;
  }
}
