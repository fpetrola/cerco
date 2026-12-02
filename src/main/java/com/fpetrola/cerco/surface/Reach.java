package com.fpetrola.cerco.surface;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * How far the surface of a module reaches: only its public interfaces and their methods, its interfaces of any
 * openness and the public constructors and static methods of public classes (promises), everything public, or
 * everything that is not private. Which one a project seals is a design decision; a survey measures the three.
 */
public enum Reach {
  INTERFACES("interfaces", Map.of(MemberKind.PROMISE, Openness.PUBLIC)),
  PROMISES("promises", Map.of(MemberKind.PROMISE, Openness.PACKAGE, MemberKind.ENTRANCE, Openness.PUBLIC)),
  PUBLIC("public", Map.of(MemberKind.PROMISE, Openness.PUBLIC, MemberKind.ENTRANCE, Openness.PUBLIC,
      MemberKind.OFFER, Openness.PUBLIC)),
  ALL("all", Map.of(MemberKind.PROMISE, Openness.PACKAGE, MemberKind.ENTRANCE, Openness.PACKAGE,
      MemberKind.OFFER, Openness.PACKAGE));

  private final String word;
  private final Map<MemberKind, Openness> least;

  Reach(String word, Map<MemberKind, Openness> least) {
    this.word = word;
    this.least = least;
  }

  /** The reach a project names in its configuration, by its word; none for a word that is not one. */
  public static Optional<Reach> from(String word) {
    return Stream.of(values()).filter(reach -> reach.word.equals(word)).findFirst();
  }

  public String word() {
    return word;
  }

  /** The least openness a member of that kind needs to be surface at this reach; none when no openness is enough. */
  Optional<Openness> least(MemberKind kind) {
    return Optional.ofNullable(least.get(kind));
  }
}
