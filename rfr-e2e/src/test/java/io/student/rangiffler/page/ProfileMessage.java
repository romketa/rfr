package io.student.rangiffler.page;

public enum ProfileMessage {

  UPDATED("Your profile is successfully updated");

  private final String text;

  ProfileMessage(String text) {
    this.text = text;
  }

  @Override
  public String toString() {
    return text;
  }
}
