package io.student.rangiffler.session.fixture;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.session.UserSession;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Optional;

public final class UserSessionFixture implements SessionFixture<UserSession> {

  private final SessionFixture<GuestSession> guest;
  private final TestUser user;
  private UserSession session;

  public UserSessionFixture(SessionFixture<GuestSession> guest, TestUser user) {
    this.guest = guest;
    this.user = user;
  }

  @Override
  public void create() {
    guest.create();
    session = guest.session().login(user);
  }

  @Override
  public UserSession session() {
    if (session == null) {
      throw new IllegalStateException(
          "UserSession of " + user.username() + " is used before create() has logged the user in");
    }
    return session;
  }

  @Override
  public void report(ExtensionContext context, Optional<Throwable> failure) {
    guest.report(context, failure);
  }

  @Override
  public void close() {
    guest.close();
  }
}
