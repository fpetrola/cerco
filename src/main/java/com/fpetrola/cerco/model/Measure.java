package com.fpetrola.cerco.model;

import java.util.Optional;

/** A size measured for a budget rule: so many lines in this file, or this method. */
public record Measure(Key key, String file, int line, int value, String detail, Optional<Reading> reading) {

  public Measure(Key key, String file, int line, int value, String detail) {
    this(key, file, line, value, detail, Optional.empty());
  }

  /** The same measure, saying which model what it measured is missing. */
  public Measure read(Reading reading) {
    return new Measure(key, file, line, value, detail, Optional.of(reading));
  }

  /** This measure as a finding of the rule that measured it, against the ceiling it went over. */
  public Finding over(int ceiling, String rule) {
    return new Finding(rule, file, line, key, detail + " (ceiling " + ceiling + ")", reading);
  }
}
