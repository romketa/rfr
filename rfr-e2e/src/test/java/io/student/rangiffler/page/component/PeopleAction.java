package io.student.rangiffler.page.component;

public enum PeopleAction {

  ADD("Add"),
  ACCEPT("Accept"),
  DECLINE("Decline"),
  CANCEL("Cancel"),
  REMOVE("Remove");

  private final String text;

  PeopleAction(String text) {
    this.text = text;
  }

  @Override
  public String toString() {
    return text;
  }
}
