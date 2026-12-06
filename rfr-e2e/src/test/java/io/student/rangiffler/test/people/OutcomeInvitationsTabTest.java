package io.student.rangiffler.test.people;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.component.PeopleAction;
import org.junit.jupiter.api.Test;

@WebTest
public class OutcomeInvitationsTabTest {

  @Test
  void shouldShowOnlyOutcomeInvitations(
      @User(outcomeInvitations = 1, incomeInvitations = 1) TestUser user, LandingPage landingPage) {
    PeopleLogin.open(user, landingPage)
        .clickOutcomeInvitationsTab()
        .table()
        .checkThatPeople(user.outcomeInvitations().getFirst().username());
  }

  @Test
  void shouldOfferWaitingAndCancelForInvitee(@User(outcomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    String invitee = user.outcomeInvitations().getFirst().username();
    PeopleLogin.open(user, landingPage)
        .clickOutcomeInvitationsTab()
        .table()
        .row()
        .checkThatWaiting(invitee)
        .checkThatActions(invitee, PeopleAction.CANCEL);
  }

  @Test
  void shouldShowEmptyStateWithoutOutcomeInvitations(@User TestUser user, LandingPage landingPage) {
    PeopleLogin.open(user, landingPage)
        .clickOutcomeInvitationsTab()
        .table()
        .checkThatEmpty();
  }
}
