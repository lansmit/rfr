package io.student.rangiffler.fixture;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.student.rangiffler.config.BrowserSettings;
import io.student.rangiffler.domain.ColorTheme;
import io.student.rangiffler.network.GqlStubs;

import java.util.Optional;
import java.util.function.Function;

final class SessionContext {

  private final Browser browser;
  private final ColorTheme theme;
  private final Function<BrowserContext, Optional<GqlStubs>> stubsFactory;
  private BrowserContext context;
  private GqlStubs stubs;

  SessionContext(Browser browser, ColorTheme theme, Function<BrowserContext, Optional<GqlStubs>> stubsFactory) {
    this.browser = browser;
    this.theme = theme;
    this.stubsFactory = stubsFactory;
  }

  Page open() {
    context = BrowserSettings.newContext(browser);
    BrowserSettings.applyTheme(context, theme);
    BrowserSettings.startTracing(context, "session");
    stubs = stubsFactory.apply(context).orElse(null);
    return context.newPage();
  }

  BrowserContext context() {
    return context;
  }

  Optional<GqlStubs> stubs() {
    return Optional.ofNullable(stubs);
  }

  void close() {
    Cleanup.runAll(
        () -> {
          if (stubs != null) {
            stubs.close();
          }
        },
        () -> {
          if (context != null) {
            context.close();
          }
        }
    );
  }
}
