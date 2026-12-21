package io.student.rangiffler.session;

import io.qameta.allure.Step;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.page.LandingPage;
import jakarta.inject.Inject;

public final class GuestSession {

  private final LandingPage landingPage;

  @Inject
  GuestSession(LandingPage landingPage) {
    this.landingPage = landingPage;
  }

  public LandingPage landing() {
    return landingPage;
  }

  @Step("Log in as {user.username} in a separate session")
  public UserSession login(TestUser user) {
    return new UserSession(user, landingPage
        .open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .checkThatAuthorized());
  }
}
