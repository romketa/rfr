package io.student.rangiffler.page.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.page.MainPage;
import jakarta.inject.Inject;
import jakarta.inject.Provider;
import jakarta.inject.Singleton;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

@Singleton
public final class PhotoCardComponent {

  private final Provider<MainPage> mainPage;
  private final Locator cards;

  @Inject
  public PhotoCardComponent(Page page, Provider<MainPage> mainPage) {
    this.mainPage = mainPage;
    this.cards = page.getByRole(AriaRole.ARTICLE);
  }

  @Step("Click like on the photo {description}")
  public MainPage clickLike(String description) {
    button(description, "like").click();
    return mainPage.get();
  }

  @Step("Click Photo actions on the photo {description}")
  public MainPage clickPhotoActions(String description) {
    button(description, "Photo actions").click();
    return mainPage.get();
  }

  @Step("Check that the photo {description} is shown")
  public PhotoCardComponent checkThatShown(String description) {
    assertThat(root(description)).isVisible();
    return this;
  }

  @Step("Check that the photo {description} is taken in {country}")
  public PhotoCardComponent checkThatCountry(String description, String country) {
    assertThat(root(description)).hasAccessibleName(country + " " + description);
    return this;
  }

  @Step("Check that the photo {description} offers Photo actions")
  public PhotoCardComponent checkThatPhotoActions(String description) {
    assertThat(button(description, "Photo actions")).isVisible();
    return this;
  }

  @Step("Check that the photo {description} offers no Photo actions")
  public PhotoCardComponent checkThatNoPhotoActions(String description) {
    assertThat(button(description, "Photo actions")).isHidden();
    return this;
  }

  @Step("Check that the photo {description} has {total} likes")
  public PhotoCardComponent checkThatLikes(String description, int total) {
    assertThat(root(description).getByText(Pattern.compile("^\\d+ likes?$")))
        .hasText(total + (total == 1 ? " like" : " likes"));
    return this;
  }

  private Locator button(String description, String name) {
    return root(description).getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName(name).setExact(true));
  }

  private Locator root(String description) {
    return cards.filter(new Locator.FilterOptions().setHasText(description));
  }
}
