package io.student.rangiffler.page;

public enum RegisterMessage {

  REGISTERED("Congratulations! You've registered!");

  private final String text;

  RegisterMessage(String text) {
    this.text = text;
  }

  @Override
  public String toString() {
    return text;
  }
}
