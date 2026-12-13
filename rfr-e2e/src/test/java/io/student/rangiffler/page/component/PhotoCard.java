package io.student.rangiffler.page.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PhotoCard {

  private final Locator self;
  private final String description;
  private final Locator actionsButton;
  private final Locator likeButton;
  private final Locator deleteMenuItem;
  private final Locator likesCounter;

  public PhotoCard(Locator self, String description) {
    this.self = self;
    this.description = description;
    this.actionsButton = self.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Photo actions").setExact(true));
    this.likeButton = self.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("like").setExact(true));
    this.likesCounter = self.getByText(Pattern.compile("^\\d+ likes?$"));
    this.deleteMenuItem = self.page().getByRole(AriaRole.MENUITEM, new Page.GetByRoleOptions().setName("Delete").setExact(true));
  }

  @Step("Check that photo '{this.description}' has {count} likes")
  public PhotoCard checkLikes(int count) {
    assertThat(likesCounter).hasText(likesText(count));
    return this;
  }

  @Step("Check ARIA snapshot of photo '{this.description}': country {country}, owner actions {own}, liked {liked}, {likes} likes")
  public PhotoCard checkAriaSnapshot(String country, boolean own, boolean liked, int likes) {
    assertThat(self).matchesAriaSnapshot("""
        - article "%1$s %2$s":
          - /children: deep-equal
          - img "%2$s"
          - text: %1$s
        %3$s  - paragraph: %2$s
          - button "like" [pressed=%4$b]
          - paragraph: %5$s
        """.formatted(country, description, own ? "  - button \"Photo actions\"\n" : "", liked, likesText(likes)));
    return this;
  }

  @Step("Delete photo '{this.description}'")
  public PhotoCard deletePhoto() {
    actionsButton.click();
    deleteMenuItem.click();
    return this;
  }

  @Step("Check that photo '{this.description}' has actions and like buttons")
  public PhotoCard checkOwnPhotoButtons() {
    assertAll("Own photo " + description + " does not show actions and like buttons",
        () -> assertThat(actionsButton).isVisible(),
        () -> assertThat(likeButton).isVisible()
    );
    return this;
  }

  @Step("Check that photo '{this.description}' has like button but no actions")
  public PhotoCard checkNoPhotoActions() {
    assertAll("Photo " + description + " is not in the feed or shows the owner's actions button",
        () -> assertThat(likeButton).isVisible(),
        () -> assertThat(actionsButton).hasCount(0)
    );
    return this;
  }

  @Step("Check screenshot of photo '{this.description}' against baseline {name}")
  public PhotoCard checkScreenshot(String name) {
    assertThat(self.getByRole(AriaRole.IMG, new Locator.GetByRoleOptions().setName(description).setExact(true)))
        .hasJSProperty("complete", true);
    new ScreenshotAssertions(BaselineStore.current()).assertMatches(name, self.screenshot(
        new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)));
    return this;
  }

  private String likesText(int likes) {
    return likes + (likes == 1 ? " like" : " likes");
  }
}
