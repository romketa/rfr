package io.student.rangiffler.page;

public enum PeopleMessage {

  INVITATION_SENT("Invitation sent"),
  INVITATION_ACCEPTED("Invitation accepted"),
  INVITATION_DECLINED("Invitation declined"),
  INVITATION_CANCELLED("Invitation cancelled"),
  FRIEND_DELETED("Friend deleted");

  private final String text;

  PeopleMessage(String text) {
    this.text = text;
  }

  @Override
  public String toString() {
    return text;
  }
}
