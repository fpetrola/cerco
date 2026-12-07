package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.project.Project;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * The carriers of a project by the keys of their parts, and the groups of parameters they share: what any two carriers have in common, three keys or more,
 * and what those groups have in common in turn. A group travels when enough methods of enough types carry it.
 */
final class CarrierIndex {
  static final int METHODS = 3;
  static final int TYPES = 2;
  private static final int FEWEST = 3;
  private final Map<Carrier, Set<String>> keys = new LinkedHashMap<>();
  private final Project project;

  CarrierIndex(List<Carrier> carriers, Project project) {
    this.project = project;
    carriers.forEach(carrier -> keys.put(carrier, carrier.keys(project)));
  }

  /** The largest group this carrier shares that travels, the first by its text on a tie. */
  Optional<Set<String>> largest(Carrier carrier) {
    return shared(carrier).stream().filter(this::travels).filter(group -> !allGeneric(carrier, group))
        .max(Comparator.comparingInt(Set<String>::size).thenComparing(String::valueOf, Comparator.reverseOrder()));
  }

  /** The members that carry the group, each once, in order. */
  List<String> carrying(Set<String> group) {
    return keys.entrySet().stream().filter(entry -> entry.getValue().containsAll(group))
        .map(entry -> entry.getKey().member()).distinct().sorted().toList();
  }

  /** How many methods carry the group, overloads once. */
  int methods(Set<String> group) {
    return (int) keys.entrySet().stream().filter(entry -> entry.getValue().containsAll(group))
        .map(entry -> entry.getKey().identity(project)).distinct().count();
  }

  /** In how many types the methods that carry the group sit. */
  int types(Set<String> group) {
    return (int) keys.entrySet().stream().filter(entry -> entry.getValue().containsAll(group))
        .map(entry -> entry.getKey().type()).distinct().count();
  }

  private boolean travels(Set<String> group) {
    return methods(group) >= METHODS && types(group) >= TYPES;
  }

  private boolean allGeneric(Carrier carrier, Set<String> group) {
    return carrier.partsIn(group, project).stream().allMatch(part -> part.generic(project));
  }

  /** What the carrier has in common with each other carrier, and what those have in common, until nothing new. */
  private Set<Set<String>> shared(Carrier carrier) {
    Set<String> own = keys.get(carrier);
    Set<Set<String>> groups = new HashSet<>();
    keys.forEach((other, theirs) -> common(own, theirs).ifPresent(groups::add));
    boolean grew = true;
    while (grew) {
      Set<Set<String>> more = new HashSet<>();
      groups.forEach(one -> groups.forEach(two -> common(one, two).ifPresent(more::add)));
      grew = groups.addAll(more);
    }
    return groups;
  }

  private Optional<Set<String>> common(Set<String> one, Set<String> two) {
    Set<String> both = new TreeSet<>(one);
    both.retainAll(two);
    return Optional.of(both).filter(group -> group.size() >= FEWEST);
  }
}
