package io.student.rangiffler.test.people;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.PeoplePage;

public final class PeopleLogin {

  private PeopleLogin() {
  }

  public static PeoplePage open(TestUser user, LandingPage landingPage) {
    return landingPage
        .open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .sidebar()
        .clickPeople();
  }
}
