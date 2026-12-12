package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.mock.MockPhoto;
import io.student.rangiffler.domain.ColorTheme;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("My travels: screenshots of the mock feed in both themes")
class MyTravelsThemeVisualTest {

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
    @Theme(ColorTheme.DARK)
    @DisplayName("Photo card matches its baseline")
    void photoCardShouldMatchBaseline(Page page, @User TestUser user, ColorTheme theme) {
      login(page, user)
          .photoCard(MockPhoto.PARIS.description())
          .checkScreenshot("travels-card-paris-light");
    }

    @Test
    @DisplayName("Feed of own photos matches its baseline")
    void ownFeedShouldMatchBaseline(Page page, @User TestUser user, ColorTheme theme) {
      login(page, user)
          .checkPhotosCount(4)
          .checkFeedScreenshot("travels-feed-only-mine-" + theme.mode());
    }
  }

  private static MyTravelsPage login(Page page, TestUser user) {
    return LandingPage.open(page)
        .clickLogin()
        .login(user.username(), user.password());
  }
}
