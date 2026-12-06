package io.student.rangiffler.test.web;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.ProfilePage;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Every saved value is checked after {@link ProfilePage#reload()}: the Apollo cache shows the
 * mutation result immediately, so only a fresh page load proves that rfr-api persisted it.
 */
@WebTest
public class ProfileTest {

  private static final Path AVATAR = classpathFile("img/avatar.png");
  // A new user gets this country from rfr-api on the first login
  private static final String DEFAULT_LOCATION = "Russian Federation";

  @Test
  void shouldSaveFirstname(@User TestUser user, LandingPage landingPage) {
    openProfile(user, landingPage)
        .fillFirstname("Ivan")
        .clickSave()
        .checkThatSuccessMessage()
        .reload()
        .checkThatFirstname("Ivan");
  }

  @Test
  void shouldSaveSurname(@User TestUser user, LandingPage landingPage) {
    openProfile(user, landingPage)
        .fillSurname("Petrov")
        .clickSave()
        .checkThatSuccessMessage()
        .reload()
        .checkThatSurname("Petrov");
  }

  @Test
  void shouldSaveLocation(@User TestUser user, LandingPage landingPage) {
    openProfile(user, landingPage)
        .selectLocation("Canada")
        .clickSave()
        .checkThatSuccessMessage()
        .reload()
        .checkThatLocation("Canada");
  }

  @Test
  void shouldSaveAvatar(@User TestUser user, LandingPage landingPage) {
    openProfile(user, landingPage)
        .uploadAvatar(AVATAR)
        .clickSave()
        .checkThatSuccessMessage()
        .reload()
        .checkThatAvatar(AVATAR);
  }

  @Test
  void shouldShowProfileCreatedBeforeFirstLogin(
      @User(firstname = "Ivan", surname = "Petrov", country = "ca") TestUser user,
      LandingPage landingPage) {
    openProfile(user, landingPage)
        .checkThatFirstname("Ivan")
        .checkThatSurname("Petrov")
        .checkThatLocation("Canada");
  }

  @Test
  void shouldDiscardUnsavedChangesOnReset(@User TestUser user, LandingPage landingPage) {
    openProfile(user, landingPage)
        .fillFirstname("Ivan")
        .fillSurname("Petrov")
        .selectLocation("Canada")
        .uploadAvatar(AVATAR)
        .clickReset()
        .checkThatFirstname("")
        .checkThatSurname("")
        .checkThatLocation(DEFAULT_LOCATION)
        .checkThatNoAvatar();
  }

  @Test
  void shouldResetToSavedProfile(@User TestUser user, LandingPage landingPage) {
    openProfile(user, landingPage)
        .fillFirstname("Ivan")
        .selectLocation("Canada")
        .clickSave()
        .checkThatSuccessMessage()
        .fillFirstname("Fedor")
        .selectLocation("France")
        .clickReset()
        .checkThatFirstname("Ivan")
        .checkThatLocation("Canada");
  }

  private static ProfilePage openProfile(TestUser user, LandingPage landingPage) {
    return landingPage
        .open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .header()
        .clickProfile();
  }

  private static Path classpathFile(String name) {
    try {
      return Path.of(Objects.requireNonNull(ProfileTest.class.getClassLoader().getResource(name),
          "Resource " + name + " is missing from the test classpath").toURI());
    } catch (URISyntaxException e) {
      throw new IllegalStateException("Resource " + name + " has an invalid URI", e);
    }
  }
}
