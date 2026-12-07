package com.fpetrola.cerco.rules;

import java.util.Set;

/**
 * A name a rule reads as the concept a primitive stands for (`address`, `rule`), unless it is too general to stand
 * for one (`value`, `text`, `index`...): the rules that read concepts in names leave those out, and their records say
 * how many signatures that left out. One closed list of the general ones for all of them, fixed by a test.
 */
record ConceptName(String name) {
  private static final Set<String> GENERIC = Set.of("value", "text", "name", "index", "id", "key", "count", "size",
      "length", "line", "message", "s", "i", "n", "x", "y", "offset", "start", "end");

  /**
   * Too general to stand for a concept of the domain, with or without a number at its end: `value1` is `value`
   * numbered (calibration F5); `address1` is still `address`.
   */
  boolean generic() {
    return GENERIC.contains(name.replaceFirst("\\d+$", ""));
  }
}
