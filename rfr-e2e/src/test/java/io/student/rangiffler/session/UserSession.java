package io.student.rangiffler.session;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.page.MainPage;

public final class UserSession {

  private final TestUser user;
  private final MainPage mainPage;

  UserSession(TestUser user, MainPage mainPage) {
    this.user = user;
    this.mainPage = mainPage;
  }

  public TestUser user() {
    return user;
  }

  public MainPage mainPage() {
    return mainPage;
  }
}
