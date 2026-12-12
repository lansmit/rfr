package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.student.rangiffler.config.BrowserSettings;
import io.student.rangiffler.domain.ColorTheme;
import io.student.rangiffler.jupiter.annotation.Theme;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

import java.util.Optional;

public class ThemeExtension implements BeforeEachCallback {

  @Override
  public void beforeEach(ExtensionContext context) {
    BrowserSettings.applyTheme(BrowserContextExtension.getOrCreateBrowserContext(context), theme(context));
  }

  public static ColorTheme theme(ExtensionContext context) {
    Optional<Theme> methodTheme = AnnotationSupport.findAnnotation(context.getRequiredTestMethod(), Theme.class);
    if (methodTheme.isPresent()) {
      return methodTheme.get().value();
    }
    for (Class<?> type = context.getRequiredTestClass(); type != null; type = type.getEnclosingClass()) {
      Optional<Theme> classTheme = AnnotationSupport.findAnnotation(type, Theme.class);
      if (classTheme.isPresent()) {
        return classTheme.get().value();
      }
    }
    return ColorTheme.LIGHT;
  }
}
