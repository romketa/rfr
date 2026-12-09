package io.student.rangiffler.test.web;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.Notification;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.test.people.PeopleLogin;
import org.junit.jupiter.api.Test;

@WebTest
public class FriendshipActionsTest {

  @Test
  void shouldDeliverInvitationToReceiver(LandingPage landingPage,
      @User(firstname = "Alice") TestUser alice,
      @Session @User(firstname = "Bob") UserSession bob) {
    String bobName = bob.user().username();
    PeopleLogin.open(alice, landingPage)
        .clickAllPeopleTab()
        .fillSearch(bobName)
        .clickSearch()
        .table()
        .row()
        .clickAdd(bobName)
        .checkThatMessage(Notification.INVITATION_SENT);
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .clickIncomeInvitationsTab()
        .table()
        .checkThatPeople(alice.username());
  }

  @Test
  void shouldMakeBothFriendsWhenInvitationIsAccepted(LandingPage landingPage,
      @Session @User(incomeInvitations = 1) UserSession bob) {
    TestUser alice = bob.user().incomeInvitations().getFirst();
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .clickIncomeInvitationsTab()
        .table()
        .row()
        .clickAccept(alice.username())
        .checkThatMessage(Notification.INVITATION_ACCEPTED);
    PeopleLogin.open(alice, landingPage).table().checkThatPeople(bob.user().username());
  }

  @Test
  void shouldRemoveInvitationForBothWhenItIsDeclined(LandingPage landingPage,
      @Session @User(incomeInvitations = 1) UserSession bob) {
    TestUser alice = bob.user().incomeInvitations().getFirst();
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .clickIncomeInvitationsTab()
        .table()
        .row()
        .clickDecline(alice.username())
        .checkThatMessage(Notification.INVITATION_DECLINED);
    PeopleLogin.open(alice, landingPage).clickOutcomeInvitationsTab().table().checkThatEmpty();
  }

  @Test
  void shouldEndFriendshipForBothWhenSenderRemovesFriend(LandingPage landingPage,
      @Session @User(friends = 1) UserSession bob) {
    TestUser alice = bob.user().friends().getFirst();
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .table()
        .row()
        .clickRemove(alice.username())
        .checkThatMessage(Notification.FRIEND_DELETED);
    PeopleLogin.open(alice, landingPage).table().checkThatEmpty();
  }

  @Test
  void shouldEndFriendshipForBothWhenReceiverRemovesFriend(LandingPage landingPage,
      @Session @User(friends = 1) UserSession bob) {
    PeopleLogin.open(bob.user().friends().getFirst(), landingPage)
        .table()
        .row()
        .clickRemove(bob.user().username())
        .checkThatMessage(Notification.FRIEND_DELETED);
    bob.mainPage().sidebar().clickPeople().table().checkThatEmpty();
  }

  @Test
  void shouldRemoveInvitationForReceiverWhenSenderCancelsIt(LandingPage landingPage,
      @Session @User(outcomeInvitations = 1) UserSession alice) {
    TestUser invitee = alice.user().outcomeInvitations().getFirst();
    alice.mainPage()
        .sidebar()
        .clickPeople()
        .clickOutcomeInvitationsTab()
        .table()
        .row()
        .clickCancel(invitee.username())
        .checkThatMessage(Notification.INVITATION_CANCELLED);
    PeopleLogin.open(invitee, landingPage)
        .clickIncomeInvitationsTab()
        .table()
        .checkThatEmpty();
  }
}
