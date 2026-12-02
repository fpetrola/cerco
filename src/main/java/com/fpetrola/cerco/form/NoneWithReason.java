package com.fpetrola.cerco.form;

import java.util.function.UnaryOperator;

/** A field that answers `none` and says why in this many characters or more. */
public final class NoneWithReason implements FieldRule {
  private final int length;
  private final UnaryOperator<String> read;

  private NoneWithReason(int length, UnaryOperator<String> read) {
    this.length = length;
    this.read = read;
  }

  /** `none` written exactly so, in lower case. */
  public static NoneWithReason exact(int length) {
    return new NoneWithReason(length, UnaryOperator.identity());
  }

  /** `none` in any case: `None`, `NONE`. */
  public static NoneWithReason anyCase(int length) {
    return new NoneWithReason(length, String::toLowerCase);
  }

  @Override
  public boolean admits(String text) {
    return read.apply(text).startsWith("none") && text.length() >= length;
  }
}
