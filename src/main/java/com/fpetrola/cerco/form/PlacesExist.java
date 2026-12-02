package com.fpetrola.cerco.form;

import java.util.function.ToIntFunction;

/** A field that names at least this many places that are really there, as the form counts them. */
public record PlacesExist(ToIntFunction<String> existing, int count) implements FieldRule {

  @Override
  public boolean admits(String text) {
    return existing.applyAsInt(text) >= count;
  }
}
