package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.model.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.PeoplePage;
import io.student.rangiffler.page.PeopleTab;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@UiTest
@DisplayName("People: tabs")
class PeopleTabsTest {

  @ParameterizedTest(name = "{0}")
  @EnumSource(PeopleTab.class)
  @DisplayName("The selected tab names its panel for screen readers")
  void selectedTabShouldNameItsPanel(PeopleTab tab, Page page, @User TestUser user) {
    login(page, user)
        .openTab(tab)
        .checkTabsAriaSnapshot(tab);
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
