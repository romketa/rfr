package io.student.rangiffler.test.web;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.annotation.WebTest;
import io.student.rangiffler.page.LandingPage;
import io.student.rangiffler.page.PeopleMessage;
import io.student.rangiffler.page.PeoplePage;
import io.student.rangiffler.session.UserSession;
import org.junit.jupiter.api.Test;

@WebTest
public class FriendshipTest {

  @Test
  void shouldDeliverInvitationToReceiver(LandingPage landingPage,
      @User(firstname = "Alice") TestUser alice,
      @Session @User(firstname = "Bob") UserSession bob) {
    String bobName = bob.user().username();
    openPeople(alice, landingPage)
        .clickAllPeopleTab()
        .fillSearch(bobName)
        .clickSearch()
        .table()
        .row()
        .clickAdd(bobName)
        .checkMessage(PeopleMessage.INVITATION_SENT)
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
    PeoplePage alicePeople = openPeople(alice, landingPage);
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .clickIncomeInvitationsTab()
        .table()
        .row()
        .clickAccept(alice.username())
        .checkMessage(PeopleMessage.INVITATION_ACCEPTED)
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
    PeoplePage alicePeople = openPeople(alice, landingPage);
    PeoplePage bobPeople = bob.mainPage()
        .sidebar()
        .clickPeople()
        .clickIncomeInvitationsTab()
        .table()
        .row()
        .clickDecline(alice.username())
        .checkMessage(PeopleMessage.INVITATION_DECLINED)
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
    PeoplePage alicePeople = openPeople(alice, landingPage);
    bob.mainPage()
        .sidebar()
        .clickPeople()
        .table()
        .row()
        .clickRemove(alice.username())
        .checkMessage(PeopleMessage.FRIEND_DELETED)
        .reload()
        .table()
        .checkNoPeople();
    alicePeople.reload().table().checkNoPeople();
  }

  @Test
  void shouldEndFriendshipForBothWhenReceiverRemovesFriend(LandingPage landingPage,
      @Session @User(friends = 1) UserSession bob) {
    PeoplePage bobPeople = bob.mainPage().sidebar().clickPeople();
    openPeople(bob.user().friends().getFirst(), landingPage)
        .table()
        .row()
        .clickRemove(bob.user().username())
        .checkMessage(PeopleMessage.FRIEND_DELETED)
        .reload()
        .table()
        .checkNoPeople();
    bobPeople.reload().table().checkNoPeople();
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
