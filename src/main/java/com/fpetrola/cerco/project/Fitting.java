package com.fpetrola.cerco.project;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The types of the project that already fit what a rule of the model finds missing, found by their signatures and
 * never by their bodies: those whose parts hold a group of names, those a concept names, and the visitors a family
 * accepts. At most three, in an order that does not change between runs, so a message can show them.
 */
public final class Fitting {
  private static final int AT_MOST = 3;
  private static final Pattern SUFFIX = Pattern.compile("(?<=[a-z0-9])(Id|Name|Key|Code|Type|Path|Size)$");
  private final Project project;

  public Fitting(Project project) {
    this.project = project;
  }

  /**
   * The types whose fields or components hold all those names: first those that hold exactly them, then the ones
   * holding fewer others, then by simple name, then by full name.
   */
  public List<Declared> holding(Set<String> names) {
    return project.everything().stream().filter(type -> type.fields().keySet().containsAll(names))
        .sorted(Comparator.comparingInt((Declared type) -> type.fields().size()).thenComparing(Declared::name)
            .thenComparing(Declared::qualified))
        .limit(AT_MOST).toList();
  }

  /**
   * The types a concept names: `rule` and `ruleId` name `Rule`, as do the suffixes Name, Key, Code, Type, Path and
   * Size. Only the project's: a type the project imports from a library is no fit.
   */
  public List<Declared> named(String concept) {
    return Stream.of(concept, SUFFIX.matcher(concept).replaceFirst("")).distinct().map(Fitting::capitalized)
        .flatMap(name -> project.everything().stream().filter(type -> type.name().equals(name)))
        .sorted(Comparator.comparing(Declared::qualified)).limit(AT_MOST).toList();
  }

  /** The visitors a family already accepts. */
  public Set<String> visitors(Family family) {
    return project.visitorsOf(family);
  }

  private static String capitalized(String name) {
    return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
  }
}
