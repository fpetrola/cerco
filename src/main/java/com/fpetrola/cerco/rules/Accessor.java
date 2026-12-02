package com.fpetrola.cerco.rules;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How a method name says it reads or writes one property. The rules were born apart and each spelled the notion its
 * own way; each spelling is a variant here, under its own name, so that every rule keeps finding what it found. The
 * property is what follows the prefix.
 */
enum Accessor {
  /** `set`, a capital, then anything: what most rules call a setter. */
  SETTER("set([A-Z].*)"),
  /** `set`, a capital, then word characters only. */
  WORD_SETTER("set([A-Z]\\w*)"),
  /** Anything that starts with `set`, `settle` and `set` itself included. */
  SET_PREFIXED("set(.*)"),
  /** `get` or `is`, a capital, then word characters only. */
  GETTER("(?:is|get)([A-Z]\\w*)"),
  /** `get` or `is`, a capital, then anything. */
  LOOSE_GETTER("(?:get|is)([A-Z].*)"),
  /** `get`, `is` or `set`, a capital, then anything: either side of a property. */
  LOOSE_ACCESSOR("(?:get|is|set)([A-Z].*)");

  private final Pattern spelled;

  Accessor(String spelled) {
    this.spelled = Pattern.compile(spelled);
  }

  /** Whether a method by that name is an accessor of this variant. */
  boolean names(String name) {
    return spelled.matcher(name).matches();
  }

  /** The property a method by that name reads or writes, when it is an accessor of this variant. */
  Optional<String> property(String name) {
    Matcher matcher = spelled.matcher(name);
    return matcher.matches() ? Optional.of(matcher.group(1)) : Optional.empty();
  }

  /** The setter that writes what a method by that name reads, when it is an accessor of this variant. */
  Optional<String> setterFor(String name) {
    return property(name).map(property -> "set" + property);
  }
}
