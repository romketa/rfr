package io.student.rangiffler.page;

public enum LoginMessage {

  BAD_CREDENTIALS("Bad credentials");

  private final String text;

  LoginMessage(String text) {
    this.text = text;
  }

  @Override
  public String toString() {
    return text;
  }
}
