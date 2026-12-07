package com.fpetrola.cerco.project;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The types of the project that already fit what a rule of the model finds missing, found by their signatures and
 * never by their bodies: those whose parts hold a group of names, those a concept names, and the visitors a family
 * accepts. At most three, in an order that does not change between runs, so a message can show them.
 */
public final class Fitting {
  private static final int AT_MOST = 3;
  private final Project project;

  public Fitting(Project project) {
    this.project = project;
  }

  /**
   * The types whose fields or components hold all those names: first those that hold exactly them, then the ones
   * holding fewer others; among as many, a record, then a type that hands down nothing but accessors (a value
   * before a type that does something with the parts); then by simple name, then by full name. No names fit
   * nothing: every type would hold them.
   */
  public List<Declared> holding(Set<String> names) {
    return holding(names, Set.of());
  }

  /**
   * The types whose fields hold all those names and, by any name, fields of all those types: a part of a project type
   * is held by its type, whatever its name. Ordered as {@link #holding(Set)}; nothing asked fits nothing.
   */
  public List<Declared> holding(Set<String> names, Set<String> types) {
    if (names.isEmpty() && types.isEmpty()) {
      return List.of();
    }
    return project.everything().stream().filter(type -> type.fields().keySet().containsAll(names))
        .filter(type -> type.fields().values().containsAll(types))
        .sorted(Comparator.comparingInt((Declared type) -> type.fields().size())
            .thenComparing(type -> !type.isRecord()).thenComparing(type -> !type.hollow())
            .thenComparing(Declared::name).thenComparing(Declared::qualified))
        .limit(AT_MOST).toList();
  }

  /**
   * The types a concept names: `rule` and `ruleId` name `Rule`, as do the suffixes Name, Key, Code, Type, Path and
   * Size. Only the project's: a type the project imports from a library is no fit. The whole word comes
   * first (`RuleId` before `Rule`), and homonyms by full name.
   */
  public List<Declared> named(String concept) {
    return new ConceptWord(concept).typeNames().stream()
        .flatMap(name -> project.everything().stream().filter(type -> type.name().equals(name))
            .sorted(Comparator.comparing(Declared::qualified))).limit(AT_MOST).toList();
  }

  /**
   * The visitors a family accepts, told by their shape and not by their name: an interface of the project that a
   * member of the family takes alone, and that has two or more operations each taking one member of the family.
   */
  public List<Declared> accepted(Family family) {
    return project.membersOf(family).stream().flatMap(member -> member.takenAlone().stream()).distinct()
        .map(project::declared).flatMap(Optional::stream)
        .filter(visitor -> visitor.visits(family)).sorted(Comparator.comparing(Declared::qualified))
        .limit(AT_MOST).toList();
  }

  /** The visitors a family already accepts, by name. */
  public Set<String> visitors(Family family) {
    return project.visitorsOf(family);
  }
}
