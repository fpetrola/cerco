package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Where;
import com.fpetrola.cerco.project.Declared;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Parts written loose in one place, parameters of a method or fields of a type, in order: where, the types the place
 * sits in (itself the innermost), the types it builds by name as written (what a method answers or makes with
 * {@code new}), its parts, and what its file imports by simple name.
 */
record Loose(Where where, List<String> owners, Set<String> builds, List<Carrier.Part> parts,
    Map<String, String> imports) implements Place {
  private static final int FEWEST = 2;

  /** The runs of two or more adjacent parts, the longest first. */
  List<List<Carrier.Part>> runs() {
    return IntStream.iterate(parts.size(), length -> length >= FEWEST, length -> length - 1).boxed()
        .flatMap(length -> IntStream.rangeClosed(0, parts.size() - length)
            .mapToObj(start -> parts.subList(start, start + length))).toList();
  }

  /** Whether the place is a type and its parts are fields, not the parameters of a method. */
  boolean kept() {
    return owners.contains(where.member());
  }

  /**
   * Whether the place builds the type, answering it or making it with {@code new}: there the parts become it. A name
   * written with a scope ({@code Book.Entry}) has to end the type's full name.
   */
  boolean builds(Declared type) {
    return builds.stream().anyMatch(built -> type.qualified().equals(built) || type.qualified().endsWith("." + built));
  }

  /**
   * Whether a type may be told to this place: not one it sits in, nor one it builds, nor a library type its file
   * names alike.
   */
  boolean mayTake(Declared type) {
    return !owners.contains(type.qualified()) && !builds(type)
        && Optional.ofNullable(imports.get(type.name())).map(imported -> imported.equals(type.qualified())).orElse(true);
  }
}
