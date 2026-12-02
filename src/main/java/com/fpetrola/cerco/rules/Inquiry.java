package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Reading;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * An inquiry into one finding: clues tried in order, each speaks or stays silent, and the first to speak is the
 * reading.
 */
final class Inquiry {
  private final List<Supplier<Optional<Reading>>> tried;

  @SafeVarargs
  Inquiry(Supplier<Optional<Reading>>... tried) {
    this.tried = List.of(tried);
  }

  Optional<Reading> first() {
    return tried.stream().map(Supplier::get).flatMap(Optional::stream).findFirst();
  }
}
