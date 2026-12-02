package com.fpetrola.cerco.form;

import java.util.Set;

/** A field that says exactly one of these values; a field left out (null, as a YAML reader leaves it) says none. */
public record OneOf(Set<String> values) implements FieldRule {

  public OneOf {
    values = Set.copyOf(values);
  }

  @Override
  public boolean admits(String text) {
    return text != null && values.contains(text);
  }
}
