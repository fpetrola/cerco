package com.fpetrola.cerco.model;

import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What names a finding in the baseline: the file it belongs to and, after a bar each, what the rule remembers about
 * the spot. It is the only place that knows the bar: rules build a key here and the baseline reads it back here.
 */
public record Key(String text) {
  private static final String BAR = "|";

  /** The key of a spot in a file: the file, then each thing the rule remembers about the spot. */
  public static Key of(String file, String... spot) {
    return new Key(Stream.concat(Stream.of(file), Arrays.stream(spot)).collect(Collectors.joining(BAR)));
  }

  /** A key as the baseline wrote it. */
  public static Key parse(String text) {
    return new Key(text);
  }

  /** A finding of a rule named by this key, at a line of its file. */
  public Finding finding(String rule, int line, String detail) {
    return new Finding(rule, file(), line, this, detail);
  }

  public String file() {
    int bar = text.indexOf(BAR);
    return bar < 0 ? text : text.substring(0, bar);
  }

  /** What the rule remembers about the spot, wherever its file lives: the same code moved keeps it. */
  public String spot() {
    return text.substring(text.indexOf(BAR) + 1);
  }

  /** Where the code is within its source root and what the rule remembers there: what a file moved to another module keeps. */
  public String place() {
    String file = file();
    int root = file.lastIndexOf("/java/");
    return of(root < 0 ? file : file.substring(root + "/java/".length()), spot()).text();
  }
}
