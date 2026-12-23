package io.student.rangiffler.test.main;

import com.microsoft.playwright.Page;
import io.student.rangiffler.domain.ColorTheme;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Main page")
class MainPageTest {

  @Test
  @DisplayName("Logged-in user sees the main page with travels map, photos and add photo button")
  void mainPageShouldBeShownAfterLogin(Page page, @User(username = "too_long_username_for_the_varchar_50_column_of_user") TestUser user) {
    LandingPage.open(page)
        .clickLogin()
        .login(user.username(), user.password())
        .checkIsOpened()
        .checkMainElements()
        .header()
        .checkUserIsLoggedIn();
  }

  @Test
  @Theme(ColorTheme.DARK)
  @DisplayName("Header tells screen readers that dark mode is on")
  void headerShouldMatchAriaSnapshotInDarkTheme(Page page, @User TestUser user, ColorTheme theme) {
    LandingPage.open(page)
        .clickLogin()
        .login(user.username(), user.password())
        .header()
        .checkAriaSnapshot(user.username(), theme);
  }
}
