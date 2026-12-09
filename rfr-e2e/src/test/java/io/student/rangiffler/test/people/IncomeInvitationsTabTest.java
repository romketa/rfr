package io.student.rangiffler.test.people;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.component.PeopleAction;
import org.junit.jupiter.api.Test;

@WebTest
public class IncomeInvitationsTabTest {

  @Test
  void shouldShowOnlyIncomeInvitations(
      @User(incomeInvitations = 1, outcomeInvitations = 1) TestUser user, LandingPage landingPage) {
    PeopleLogin.open(user, landingPage)
        .clickIncomeInvitationsTab()
        .table()
        .checkThatPeople(user.incomeInvitations().getFirst().username());
  }

  @Test
  void shouldOfferAcceptAndDeclineForInviter(@User(incomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    PeopleLogin.open(user, landingPage)
        .clickIncomeInvitationsTab()
        .table()
        .row()
        .checkThatActions(user.incomeInvitations().getFirst().username(), PeopleAction.ACCEPT,
            PeopleAction.DECLINE);
  }

  @Test
  void shouldShowEmptyStateWithoutIncomeInvitations(@User TestUser user, LandingPage landingPage) {
    PeopleLogin.open(user, landingPage)
        .clickIncomeInvitationsTab()
        .table()
        .checkThatEmpty();
  }
}
