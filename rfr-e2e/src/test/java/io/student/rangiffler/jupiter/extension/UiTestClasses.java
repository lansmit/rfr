package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.jupiter.annotation.UiTest;
import org.junit.platform.commons.support.AnnotationSupport;

final class UiTestClasses {

  private UiTestClasses() {
  }

  // a @Nested class runs under the @UiTest of its outermost class
  static boolean isUiTest(Class<?> testClass) {
    for (Class<?> type = testClass; type != null; type = type.getEnclosingClass()) {
      if (AnnotationSupport.isAnnotated(type, UiTest.class)) {
        return true;
      }
    }
    return false;
  }
}
