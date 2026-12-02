package com.fpetrola.cerco.form;

/** A field that says at least this many characters, not counting the space around them. */
public record AtLeast(int length) implements FieldRule {

  @Override
  public boolean admits(String text) {
    return text.strip().length() >= length;
  }

  @Override
  public String asks(String what) {
    return what + " (at least " + length + " characters)";
  }
}
