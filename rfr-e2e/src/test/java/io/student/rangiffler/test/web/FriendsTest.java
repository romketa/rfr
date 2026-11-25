package io.student.rangiffler.test.web;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.PeopleMessage;
import io.student.rangiffler.page.PeoplePage;
import org.junit.jupiter.api.Test;

@WebTest
public class FriendsTest {

  @Test
  void shouldShowIncomeInvitationToInvitee(@User(outcomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    openPeople(user.outcomeInvitations().getFirst(), landingPage)
        .clickIncomeInvitationsTab()
        .table()
        .checkPeople(user.username());
  }

  @Test
  void shouldCancelOutcomeInvitation(@User(outcomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    openPeople(user, landingPage)
        .clickOutcomeInvitationsTab()
        .table()
        .row()
        .clickCancel(user.outcomeInvitations().getFirst().username())
        .checkMessage(PeopleMessage.INVITATION_CANCELLED)
        .reload()
        .clickOutcomeInvitationsTab()
        .table()
        .checkPeople();
  }

  @Test
  void shouldShowOutcomeInvitationToInviter(@User(incomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    openPeople(user.incomeInvitations().getFirst(), landingPage)
        .clickOutcomeInvitationsTab()
        .table()
        .checkPeople(user.username());
  }

  @Test
  void shouldAcceptIncomeInvitation(@User(incomeInvitations = 1) TestUser user,
      LandingPage landingPage) {
    TestUser inviter = user.incomeInvitations().getFirst();
    openPeople(user, landingPage)
        .clickIncomeInvitationsTab()
        .table()
        .row()
        .clickAccept(inviter.username())
        .checkMessage(PeopleMessage.INVITATION_ACCEPTED)
        .reload()
        .table()
        .checkPeople(inviter.username());
  }

  private static PeoplePage openPeople(TestUser user, LandingPage landingPage) {
    return landingPage
        .open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .sidebar()
        .clickPeople();
  }
}
