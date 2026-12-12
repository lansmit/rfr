package io.student.rangiffler.page.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.PeopleAction;

import java.util.List;
import java.util.stream.Collectors;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PeopleRow {

  private final Locator self;
  private final String username;
  private final Locator buttons;
  private final Locator waitingLabel;

  public PeopleRow(Locator self, String username) {
    this.self = self;
    this.username = username;
    this.buttons = self.getByRole(AriaRole.BUTTON);
    this.waitingLabel = self.getByText("Waiting...", new Locator.GetByTextOptions().setExact(true));
  }

  @Step("Click Add for {this.username}")
  public PeopleRow clickAdd() {
    button(PeopleAction.ADD).click();
    return this;
  }

  @Step("Click Accept for {this.username}")
  public PeopleRow clickAccept() {
    button(PeopleAction.ACCEPT).click();
    return this;
  }

  @Step("Click Decline for {this.username}")
  public PeopleRow clickDecline() {
    button(PeopleAction.DECLINE).click();
    return this;
  }

  @Step("Click Cancel for {this.username}")
  public PeopleRow clickCancel() {
    button(PeopleAction.CANCEL).click();
    return this;
  }

  @Step("Click Remove for {this.username}")
  public PeopleRow clickRemove() {
    button(PeopleAction.REMOVE).click();
    return this;
  }

  @Step("Check that {this.username} has status {status}")
  public PeopleRow checkStatus(FriendStatus status) {
    assertAll("Row of " + username + " does not match status " + status,
        () -> assertThat(buttons).hasText(status.actions().stream().map(PeopleAction::title).toArray(String[]::new)),
        () -> {
          if (status.waiting()) {
            assertThat(waitingLabel).isVisible();
          } else {
            assertThat(waitingLabel).isHidden();
          }
        }
    );
    return this;
  }

  @Step("Check ARIA snapshot of {this.username} without first name and surname: country {country}, status {status}")
  public PeopleRow checkAriaSnapshot(String country, FriendStatus status) {
    return checkAriaSnapshot("---", "---", country, status);
  }

  @Step("Check ARIA snapshot of {this.username}: first name {firstname}, surname {surname}, country {country}, status {status}")
  public PeopleRow checkAriaSnapshot(String firstname, String surname, String country, FriendStatus status) {
    List<String> buttons = status.actions().stream().map(PeopleAction::title).toList();
    assertThat(self).matchesAriaSnapshot("""
        - row "%1$s %2$s %3$s %4$s %5$s":
          - /children: deep-equal
          - cell
          - rowheader "%1$s"
          - cell "%2$s"
          - cell "%3$s"
          - cell "%4$s"
          - cell "%5$s":
        %6$s
        """.formatted(username, firstname, surname, country,
        status.labels().collect(Collectors.joining(" ")),
        status.labels()
            .map(label -> buttons.contains(label) ? "    - button \"" + label + "\"" : "    - text: " + label)
            .collect(Collectors.joining("\n"))));
    return this;
  }

  private Locator button(PeopleAction action) {
    return self.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(action.title()).setExact(true));
  }
}
