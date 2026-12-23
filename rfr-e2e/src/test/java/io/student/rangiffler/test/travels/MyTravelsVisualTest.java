package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.mock.MockPhoto;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("My travels: screenshots of the mock feed")
class MyTravelsVisualTest {

  @Test
  @DisplayName("Photo card matches its baseline")
  void photoCardShouldMatchBaseline(Page page, @User TestUser user) {
    login(page, user)
        .photoCard(MockPhoto.PARIS.description())
        .checkScreenshot("travels-card-paris-dark");
  }

  @Test
  @DisplayName("Feed of own photos matches its baseline")
  void ownFeedShouldMatchBaseline(Page page, @User TestUser user) {
    login(page, user)
        .checkPhotosCount(4)
        .checkFeedScreenshot("travels-feed-only-mine");
  }

  private static MyTravelsPage login(Page page, TestUser user) {
    return LandingPage.open(page)
        .clickLogin()
        .login(user.username(), user.password());
  }
}
