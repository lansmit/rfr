package io.student.rangiffler.page.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.ColorTheme;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.ProfilePage;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class Header {

  private final Page page;
  private final Locator self;
  private final Locator profileLink;
  private final Locator logoutButton;

  public Header(Page page) {
    this.page = page;
    this.self = page.getByRole(AriaRole.BANNER);
    this.profileLink = self.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Profile").setExact(true));
    this.logoutButton = self.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Logout").setExact(true));
  }

  @Step("Open profile from header")
  public ProfilePage openProfile() {
    profileLink.click();
    return new ProfilePage(page);
  }

  @Step("Log out from Header")
  public LandingPage clickLogout() {
    logoutButton.click();
    return new LandingPage(page);
  }

  @Step("Check ARIA snapshot of header for {username} in {theme} theme")
  public Header checkAriaSnapshot(String username, ColorTheme theme) {
    assertThat(self).matchesAriaSnapshot("""
        - banner:
          - /children: deep-equal
          - button "open drawer"
          - link "Rangiffler":
            - /url: /my-travels
            - heading "Rangiffler" [level=1]
          - button "Toggle dark mode"%2$s
          - link "Profile":
            - /url: /profile
            - text: %1$s
          - button "Logout"
        """.formatted(username.substring(0, 1).toUpperCase(),
        // Playwright leaves aria-pressed="false" out of the snapshot, so only the dark theme shows the state
        theme == ColorTheme.DARK ? " [pressed]" : ""));
    return this;
  }

  @Step("Check that header of an authenticated user is shown")
  public Header checkUserIsLoggedIn() {
    assertAll("Header does not show an authenticated user",
        () -> assertThat(profileLink).hasText("No such text"),
        () -> assertThat(logoutButton).isVisible()
    );
    return this;
  }
}
