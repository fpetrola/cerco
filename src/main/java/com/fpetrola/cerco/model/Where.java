package com.fpetrola.cerco.model;

import java.util.stream.Stream;

/** Where a rule saw something: the file, the line, and the member it sits in, as the baseline names it. */
public record Where(String file, int line, String member) {

  /** The key of this place: its file, its member, and what the rule remembers about it here. */
  private Key key(String... remembered) {
    return Key.of(file, Stream.concat(Stream.of(member), Stream.of(remembered)).toArray(String[]::new));
  }

  /** A finding of a rule at this place, keyed by its member and what the rule remembers about it here. */
  public Finding finding(String rule, String detail, String... remembered) {
    return key(remembered).finding(rule, line, detail);
  }
}
