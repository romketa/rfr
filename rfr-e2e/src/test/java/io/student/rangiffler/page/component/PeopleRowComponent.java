package io.student.rangiffler.page.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.page.PeoplePage;
import jakarta.inject.Inject;
import jakarta.inject.Provider;
import jakarta.inject.Singleton;

import java.util.Arrays;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

@Singleton
public final class PeopleRowComponent {

  private final Page page;
  private final Provider<PeoplePage> peoplePage;
  private final Locator rows;

  @Inject
  public PeopleRowComponent(Page page, Provider<PeoplePage> peoplePage) {
    this.page = page;
    this.peoplePage = peoplePage;
    this.rows = page.getByRole(AriaRole.TABPANEL).getByTestId("people-row");
  }

  @Step("Click Add for {username}")
  public PeoplePage clickAdd(String username) {
    return click(username, PeopleAction.ADD);
  }

  @Step("Click Accept for {username}")
  public PeoplePage clickAccept(String username) {
    return click(username, PeopleAction.ACCEPT);
  }

  @Step("Click Decline for {username}")
  public PeoplePage clickDecline(String username) {
    return click(username, PeopleAction.DECLINE);
  }

  @Step("Click Cancel for {username}")
  public PeoplePage clickCancel(String username) {
    return click(username, PeopleAction.CANCEL);
  }

  @Step("Click Remove for {username}")
  public PeoplePage clickRemove(String username) {
    return click(username, PeopleAction.REMOVE);
  }

  @Step("Check that {username} is shown")
  public PeopleRowComponent checkThatShown(String username) {
    assertThat(root(username)).isVisible();
    return this;
  }

  @Step("Check that the actions of {username} are {buttons}")
  public PeopleRowComponent checkThatActions(String username, PeopleAction... buttons) {
    assertThat(actions(username)).hasText(
        Arrays.stream(buttons).map(PeopleAction::toString).toArray(String[]::new));
    return this;
  }

  @Step("Check that {username} is marked as waiting")
  public PeopleRowComponent checkThatWaiting(String username) {
    assertThat(root(username).getByText("Waiting...")).isVisible();
    return this;
  }

  Locator rows() {
    return rows;
  }

  private PeoplePage click(String username, PeopleAction button) {
    actions(username).filter(new Locator.FilterOptions().setHasText(button.toString())).click();
    return peoplePage.get();
  }

  private Locator actions(String username) {
    return root(username).getByRole(AriaRole.BUTTON);
  }

  private Locator root(String username) {
    return rows.filter(new Locator.FilterOptions().setHas(
        page.getByText(username, new Page.GetByTextOptions().setExact(true))));
  }
}
