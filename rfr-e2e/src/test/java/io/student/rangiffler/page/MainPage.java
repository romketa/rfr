package io.student.rangiffler.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import io.student.rangiffler.config.Config;
import io.student.rangiffler.page.component.HeaderComponent;
import io.student.rangiffler.page.component.PhotoCardComponent;
import io.student.rangiffler.page.component.SidebarComponent;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

@Singleton
public final class MainPage {

  public static final String URL = Config.frontUrl() + "/my-travels";

  private final Page page;
  private final HeaderComponent header;
  private final SidebarComponent sidebar;
  private final PhotoCardComponent photoCard;
  private final Locator photoCards;
  private final Locator onlyMyTravelsButton;
  private final Locator withFriendsButton;
  private final Locator visitedCountriesButton;
  private final Locator visitedCountriesList;
  private final Locator countryFilter;
  private final Locator resetCountryFilterButton;

  @Inject
  public MainPage(Page page, HeaderComponent header, SidebarComponent sidebar,
      PhotoCardComponent photoCard) {
    this.page = page;
    this.header = header;
    this.sidebar = sidebar;
    this.photoCard = photoCard;
    this.photoCards = page.getByRole(AriaRole.ARTICLE);
    this.onlyMyTravelsButton = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("Only my travels").setExact(true));
    this.withFriendsButton = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName("With friends").setExact(true));
    this.visitedCountriesButton = page.getByRole(AriaRole.BUTTON)
        .filter(new Locator.FilterOptions().setHasText(Pattern.compile("countr(y|ies) visited$")));
    this.visitedCountriesList = page.getByRole(AriaRole.TOOLTIP);
    this.countryFilter = page.getByRole(AriaRole.BUTTON,
        new Page.GetByRoleOptions().setName(Pattern.compile("^Country filter: ")));
    this.resetCountryFilterButton = countryFilter.getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName("Reset country filter").setExact(true));
  }

  @Step("Open my travels page")
  public MainPage open() {
    page.navigate(URL);
    return this;
  }

  public HeaderComponent header() {
    return header;
  }

  public SidebarComponent sidebar() {
    return sidebar;
  }

  public PhotoCardComponent photo() {
    return photoCard;
  }

  @Step("Click Logout")
  public LandingPage clickLogout() {
    return header.clickLogout();
  }

  @Step("Click Only my travels")
  public MainPage clickOnlyMyTravels() {
    onlyMyTravelsButton.click();
    return this;
  }

  @Step("Click With friends")
  public MainPage clickWithFriends() {
    withFriendsButton.click();
    return this;
  }

  @Step("Click the visited countries counter")
  public MainPage clickVisitedCountries() {
    visitedCountriesButton.click();
    return this;
  }

  @Step("Select country {country} in the visited countries list")
  public MainPage selectCountry(String country) {
    visitedCountriesList.getByRole(AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName(country).setExact(true)).press("Enter");
    return this;
  }

  @Step("Click Reset country filter")
  public MainPage clickResetCountryFilter() {
    resetCountryFilterButton.click();
    return this;
  }

  @Step("Check that the user is authorized")
  public MainPage checkThatAuthorized() {
    assertThat(page).hasURL(Pattern.compile("/my-travels$"));
    header.checkThatAuthorized();
    return this;
  }

  @Step("Check that {count} photos are shown")
  public MainPage checkThatPhotosCount(int count) {
    assertThat(photoCards).hasCount(count);
    return this;
  }

  @Step("Check that {count} countries are visited")
  public MainPage checkThatVisitedCountries(int count) {
    assertThat(visitedCountriesButton)
        .hasText(count + (count == 1 ? " country visited" : " countries visited"));
    return this;
  }

  @Step("Check that photos are filtered by country {country}")
  public MainPage checkThatCountryFilter(String country) {
    assertThat(countryFilter).hasAccessibleName("Country filter: " + country);
    return this;
  }

  @Step("Check that photos are not filtered by country")
  public MainPage checkThatNoCountryFilter() {
    assertThat(countryFilter).isHidden();
    return this;
  }
}
