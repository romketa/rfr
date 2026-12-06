package io.student.rangiffler.test.web;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.Notification;
import io.student.rangiffler.page.PeoplePage;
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
        .checkMessage(Notification.INVITATION_SENT)
        .reload()
        .clickOutcomeInvitationsTab()
        .table()
        .checkPeople(bobName);
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .clickIncomeInvitationsTab()
        .table()
        .checkPeople(alice.username());
  }

  @Test
  void shouldMakeBothFriendsWhenInvitationIsAccepted(LandingPage landingPage,
      @Session @User(incomeInvitations = 1) UserSession bob) {
    TestUser alice = bob.user().incomeInvitations().getFirst();
    PeoplePage alicePeople = PeopleLogin.open(alice, landingPage);
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .clickIncomeInvitationsTab()
        .table()
        .row()
        .clickAccept(alice.username())
        .checkMessage(Notification.INVITATION_ACCEPTED)
        .reload()
        .table()
        .checkPeople(alice.username());
    alicePeople.reload().table().checkPeople(bob.user().username());
    alicePeople.clickOutcomeInvitationsTab().table().checkNoPeople();
  }

  @Test
  void shouldRemoveInvitationForBothWhenItIsDeclined(LandingPage landingPage,
      @Session @User(incomeInvitations = 1) UserSession bob) {
    TestUser alice = bob.user().incomeInvitations().getFirst();
    PeoplePage alicePeople = PeopleLogin.open(alice, landingPage);
    PeoplePage bobPeople = bob.mainPage()
        .sidebar()
        .clickPeople()
        .clickIncomeInvitationsTab()
        .table()
        .row()
        .clickDecline(alice.username())
        .checkMessage(Notification.INVITATION_DECLINED)
        .reload();
    bobPeople.table().checkNoPeople();
    bobPeople.clickIncomeInvitationsTab().table().checkNoPeople();
    alicePeople.reload().table().checkNoPeople();
    alicePeople.clickOutcomeInvitationsTab().table().checkNoPeople();
  }

  @Test
  void shouldEndFriendshipForBothWhenSenderRemovesFriend(LandingPage landingPage,
      @Session @User(friends = 1) UserSession bob) {
    TestUser alice = bob.user().friends().getFirst();
    PeoplePage alicePeople = PeopleLogin.open(alice, landingPage);
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .table()
        .row()
        .clickRemove(alice.username())
        .checkMessage(Notification.FRIEND_DELETED)
        .reload()
        .table()
        .checkNoPeople();
    alicePeople.reload().table().checkNoPeople();
  }

  @Test
  void shouldEndFriendshipForBothWhenReceiverRemovesFriend(LandingPage landingPage,
      @Session @User(friends = 1) UserSession bob) {
    PeoplePage bobPeople = bob.mainPage().sidebar().clickPeople();
    PeopleLogin.open(bob.user().friends().getFirst(), landingPage)
        .table()
        .row()
        .clickRemove(bob.user().username())
        .checkMessage(Notification.FRIEND_DELETED)
        .reload()
        .table()
        .checkNoPeople();
    bobPeople.reload().table().checkNoPeople();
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
        .checkMessage(Notification.INVITATION_CANCELLED);
    PeopleLogin.open(invitee, landingPage)
        .clickIncomeInvitationsTab()
        .table()
        .checkPeople(alice.user().username());
  }
}
