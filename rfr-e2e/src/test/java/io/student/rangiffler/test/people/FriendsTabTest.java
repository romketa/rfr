package io.student.rangiffler.test.people;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.component.PeopleAction;
import org.junit.jupiter.api.Test;

@WebTest
public class FriendsTabTest {

  @Test
  void shouldShowOnlyFriends(@User(friends = 1, incomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    PeopleLogin.open(user, landingPage)
        .table()
        .checkThatPeople(user.friends().getFirst().username());
  }

  @Test
  void shouldOfferRemoveForFriend(@User(friends = 1) TestUser user, LandingPage landingPage) {
    PeopleLogin.open(user, landingPage)
        .table()
        .row()
        .checkThatActions(user.friends().getFirst().username(), PeopleAction.REMOVE);
  }

  @Test
  void shouldShowEmptyStateWithoutFriends(@User TestUser user, LandingPage landingPage) {
    PeopleLogin.open(user, landingPage)
        .table()
        .checkThatEmpty();
  }
}
