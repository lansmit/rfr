package io.student.rangiffler.domain;

public enum ColorTheme {
  LIGHT("light"),
  DARK("dark");

  private final String mode;

  ColorTheme(String mode) {
    this.mode = mode;
  }

  public String mode() {
    return mode;
  }
}
