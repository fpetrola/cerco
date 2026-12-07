package com.fpetrola.cerco.measure;

import java.util.Locale;

/** A part of a module the mirror tells as a percentage, with what the Smalltalk corpus (s2) gave for it. */
public enum Share {
  NO_CONDITIONAL("no-cond%", "78.3"),
  REDEFINES("redefines%", "24.0"),
  TYPE_DECISIONS("type-dec%", "0.4"),
  IN_FAMILIES("families%", "45.8"),
  FORWARD_FIELD("fwd-field%", "5.7"),
  FORWARD_SELF("fwd-self%", "8.9"),
  HANDED_WALKS("int-iter%", "72.7"),
  USES_OBJECT("uses-self%", "90.3"),
  ONLY_DATA("data-only%", "2.0");

  private final String word;
  private final String smalltalk;

  Share(String word, String smalltalk) {
    this.word = word;
    this.smalltalk = smalltalk;
  }

  /** The column's heading, in a column of that format. */
  public String headed(String format) {
    return String.format(Locale.ROOT, format, word);
  }

  /** What s2 measured, as the mirror prints it. */
  public String smalltalk() {
    return smalltalk;
  }
}
