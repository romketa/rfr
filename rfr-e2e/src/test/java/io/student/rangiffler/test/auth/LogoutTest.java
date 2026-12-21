package io.student.rangiffler.test.auth;

import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.session.UserSession;
import org.junit.jupiter.api.Test;

@WebTest
public class LogoutTest {

  @Test
  void shouldKeepSessionAuthorizedWhenUserLogsOutInAnotherWindow(LandingPage landingPage,
      @Session @User(friends = 1) UserSession bob) {
    landingPage
        .open()
        .clickLogin()
        .fillLoginForm(bob.user().username(), bob.user().password())
        .clickSignIn()
        .clickLogout()
        .checkThatGuest();
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .table()
        .checkThatPeople(bob.user().friends().getFirst().username());
  }
}
