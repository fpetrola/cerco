package com.fpetrola.cerco.maven;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * A value made the first time it is asked for, and the same one every time after. Not thread-safe (one goal
 * execution, one thread); the supplier must not return null.
 */
final class Once<T> implements Supplier<T> {
  private final Supplier<T> making;
  private Optional<T> made = Optional.empty();

  Once(Supplier<T> making) {
    this.making = making;
  }

  @Override
  public T get() {
    made = made.or(() -> Optional.of(making.get()));
    return made.orElseThrow();
  }
}
