package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.student.rangiffler.config.BrowserSettings;
import io.student.rangiffler.domain.ColorTheme;
import io.student.rangiffler.jupiter.annotation.Theme;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;

import java.util.Optional;

public class ThemeExtension implements BeforeEachCallback, ParameterResolver {

  @Override
  public void beforeEach(ExtensionContext context) {
    if (!UiTestClasses.isUiTest(context.getRequiredTestClass())) {
      throw new ExtensionConfigurationException("@Theme needs a browser: annotate the test class with @UiTest");
    }
    BrowserSettings.applyTheme(BrowserContextExtension.getOrCreateBrowserContext(context), theme(context));
  }

  @Override
  public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    return parameterContext.getParameter().getType() == ColorTheme.class
        && extensionContext.getTestMethod().filter(parameterContext.getDeclaringExecutable()::equals).isPresent();
  }

  @Override
  public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    return theme(extensionContext);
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
