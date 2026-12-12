package io.student.rangiffler.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.network.AppResponses;
import io.student.rangiffler.page.component.Header;
import io.student.rangiffler.page.component.PeopleTable;
import io.student.rangiffler.page.component.Snackbar;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;

import java.util.Arrays;
import java.util.stream.Collectors;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public final class PeoplePage {

  public static final String URL = TestConfig.frontUrl() + "/people";

  private final Page page;
  private final Header header;
  private final PeopleTable table;
  private final Snackbar snackbar;
  private final Locator searchInput;
  private final Locator searchButton;
  private final Locator content;
  private Response peopleResponse;

  public PeoplePage(Page page) {
    this.page = page;
    this.header = new Header(page);
    this.table = new PeopleTable(page);
    this.snackbar = new Snackbar(page);

    Locator main = page.getByRole(AriaRole.MAIN);
    this.content = main.getByTestId("people-page");

    this.searchInput = main.getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName("search people").setExact(true));
    this.searchButton = main.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("search").setExact(true));
  }

  public Header header() {
    return header;
  }

  public PeopleTable table() {
    return table;
  }

  @Step("Open people page")
  public static PeoplePage open(Page page) {
    return openedBy(page, () -> page.navigate(URL));
  }

  // the page opens on the Friends tab: its list is the response checkNoPeople() reads
  static PeoplePage openedBy(Page page, Runnable navigation) {
    PeoplePage peoplePage = new PeoplePage(page);
    peoplePage.peopleResponse = page.waitForResponse(
        AppResponses.friendsLoaded(),
        new Page.WaitForResponseOptions().setTimeout(TestConfig.navigationTimeout().toMillis()),
        navigation);
    return peoplePage;
  }

  @Step("Reload people page")
  public PeoplePage reload() {
    peopleResponse = page.waitForResponse(AppResponses.friendsLoaded(), () -> page.reload());
    return this;
  }

  // a click on the already selected tab doesn't remount the table, so no request would come
  @Step("Open '{tab}' tab")
  public PeoplePage openTab(PeopleTab tab) {
    Locator tabLocator = page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName(tab.title()).setExact(true));
    if (!"true".equals(tabLocator.getAttribute("aria-selected"))) {
      peopleResponse = page.waitForResponse(tab.loaded(), tabLocator::click);
    }
    return this;
  }

  @Step("Click '{tab}' tab without waiting for its list")
  public PeoplePage clickTab(PeopleTab tab) {
    page.getByRole(AriaRole.TAB, new Page.GetByRoleOptions().setName(tab.title()).setExact(true)).click();
    return this;
  }

  @Step("Search people: {query}")
  public PeoplePage searchPeople(String query) {
    searchInput.fill(query);
    searchButton.click();
    return this;
  }

  @Step("Check notification on People page: {notification}")
  public PeoplePage checkNotification(Notification notification) {
    snackbar.checkShown(notification);
    return this;
  }

  @Step("Check notification on People page with the server message: {message}")
  public PeoplePage checkServerMessage(String message) {
    snackbar.checkServerMessage(message);
    return this;
  }

  @Step("Check ARIA snapshot of People tabs with '{selected}' selected")
  public PeoplePage checkTabsAriaSnapshot(PeopleTab selected) {
    assertThat(content).matchesAriaSnapshot("""
        - heading "People" [level=2]
        - tablist "People tabs":
          - /children: deep-equal
        %1$s
        - tabpanel "%2$s"
        """.formatted(Arrays.stream(PeopleTab.values())
            .map(tab -> "  - tab \"" + tab.title() + "\"" + (tab == selected ? " [selected]" : ""))
            .collect(Collectors.joining("\n")),
        selected.title()));
    return this;
  }

  @Step("Check screenshot of People page against baseline {name}")
  public PeoplePage checkScreenshot(String name) {
    content.getByRole(AriaRole.IMG).all().forEach(image -> assertThat(image).hasJSProperty("complete", true));
    new ScreenshotAssertions(BaselineStore.current()).assertMatches(name, content.screenshot(
        new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)));
    return this;
  }

  @Step("Check that people list is empty")
  public PeoplePage checkNoPeople() {
    assertNotNull(peopleResponse, "people list was not loaded through open(), reload() or a tab method");
    AppResponses.checkPeopleListEmpty(peopleResponse);
    table.checkEmpty();
    return this;
  }
}
