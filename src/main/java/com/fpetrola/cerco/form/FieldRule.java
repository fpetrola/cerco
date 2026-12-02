package com.fpetrola.cerco.form;

import java.util.List;

/** What a field of a form has to say to count as answered. */
public interface FieldRule {

  boolean admits(String text);

  /** What the rule asks of a field that does not pass it, given what the field is for. */
  default String asks(String what) {
    return what;
  }

  /** Nothing when the field passes; otherwise what it still has to say. */
  default List<String> problems(String text, String what) {
    return admits(text) ? List.of() : List.of(asks(what));
  }

  /** A field that passes this rule or the other one. */
  default FieldRule or(FieldRule other) {
    return text -> admits(text) || other.admits(text);
  }
}
