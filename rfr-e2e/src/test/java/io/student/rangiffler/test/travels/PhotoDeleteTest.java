package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.mock.MockFeed;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.network.AwaitedGqlOperation;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@UiTest
@DisplayName("My travels: delete photo")
class PhotoDeleteTest {

  private static final MockFeed ONLY_MINE = MockFeed.onlyMine();

  @Test
  @DisplayName("Deleted photo disappears from the feed after reload")
  void deletedPhotoShouldDisappearAfterReload(Page page, @User TestUser user) {
    String description = ONLY_MINE.ownPhotos().getFirst().description();
    List<String> remaining = ONLY_MINE.descriptions().stream()
        .filter(photo -> !photo.equals(description))
        .toList();

    MyTravelsPage myTravelsPage = LandingPage.open(page)
        .clickLogin()
        .login(user.username(), user.password())
        .checkPhotos(ONLY_MINE.descriptions());
    myTravelsPage.photoCard(description).deletePhoto();
    myTravelsPage.checkNotification(Notification.PROFILE_UPDATED);
    new AwaitedGqlOperation(page, "GetFeed", myTravelsPage::reload).await();
    myTravelsPage.checkPhotos(remaining);
  }
}
