package io.student.rangiffler.test.web;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.Notification;
import io.student.rangiffler.test.people.PeopleLogin;
import org.junit.jupiter.api.Test;

@WebTest
public class FriendsTest {

  @Test
  void shouldShowIncomeInvitationToInvitee(@User(outcomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    PeopleLogin.open(user.outcomeInvitations().getFirst(), landingPage)
        .clickIncomeInvitationsTab()
        .table()
        .checkThatPeople(user.username());
  }

  @Test
  void shouldCancelOutcomeInvitation(@User(outcomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    PeopleLogin.open(user, landingPage)
        .clickOutcomeInvitationsTab()
        .table()
        .row()
        .clickCancel(user.outcomeInvitations().getFirst().username())
        .checkThatMessage(Notification.INVITATION_CANCELLED)
        .reload()
        .clickOutcomeInvitationsTab()
        .table()
        .checkThatPeople();
  }

  @Test
  void shouldShowOutcomeInvitationToInviter(@User(incomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    PeopleLogin.open(user.incomeInvitations().getFirst(), landingPage)
        .clickOutcomeInvitationsTab()
        .table()
        .checkThatPeople(user.username());
  }

  @Test
  void shouldAcceptIncomeInvitation(@User(incomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    TestUser inviter = user.incomeInvitations().getFirst();
    PeopleLogin.open(user, landingPage)
        .clickIncomeInvitationsTab()
        .table()
        .row()
        .clickAccept(inviter.username())
        .checkThatMessage(Notification.INVITATION_ACCEPTED)
        .reload()
        .table()
        .checkThatPeople(inviter.username());
  }
}
