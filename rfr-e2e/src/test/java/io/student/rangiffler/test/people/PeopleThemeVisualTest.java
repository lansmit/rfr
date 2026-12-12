package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.domain.ColorTheme;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.PeoplePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("People: screenshots in both themes")
class PeopleThemeVisualTest {

  @Nested
  @Theme(ColorTheme.LIGHT)
  @DisplayName("Light theme")
  class Light extends Screens {
  }

  @Nested
  @Theme(ColorTheme.DARK)
  @DisplayName("Dark theme")
  class Dark extends Screens {
  }

  abstract static class Screens {

    @Test
    @DisplayName("Empty Friends tab matches its baseline")
    void emptyFriendsTabShouldMatchBaseline(Page page, @User TestUser user, ColorTheme theme) {
      login(page, user)
          .checkNoPeople()
          .checkScreenshot("people-friends-empty-" + theme.mode());
    }
  }

  private static PeoplePage login(Page page, TestUser user) {
    LandingPage.open(page)
        .clickLogin()
        .login(user.username(), user.password())
        .header()
        .checkUserIsLoggedIn();
    return PeoplePage.open(page);
  }
}
