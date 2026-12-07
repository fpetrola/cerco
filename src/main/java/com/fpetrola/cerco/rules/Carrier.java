package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Where;
import com.fpetrola.cerco.project.Project;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** A method that carries three to nine parameters: where, in which type, its name, and its parts in order. */
record Carrier(Where where, String type, String method, List<Carrier.Part> parts) implements Place {
  /** One parameter: its type and its name, as written. */
  record Part(String type, String name) {
    private static final Set<String> PRIMITIVES = Set.of("String", "int", "long");

    /** Whether the part is of a type a concept travels as: a String, an int or a long. */
    boolean primitive() {
      return PRIMITIVES.contains(type);
    }

    /** How the part is compared: a type of the project by its type alone, anything else by type and name. */
    String key(Project project) {
      return project.declares(type) ? type : type + " " + name;
    }

    /** Whether the part says nothing of a concept: not of a project type, and a name too general. */
    boolean generic(Project project) {
      return !project.declares(type) && new ConceptName(name).generic();
    }
  }

  /** The method as a carrier counts once whatever its overloads: its type and its name. */
  String identity() {
    return type + "#" + method;
  }

  Set<String> keys(Project project) {
    return parts.stream().map(part -> part.key(project)).collect(Collectors.toCollection(TreeSet::new));
  }

  /** Its parts whose key is in the group, in order. */
  List<Part> partsIn(Set<String> group, Project project) {
    return parts.stream().filter(part -> group.contains(part.key(project))).toList();
  }
}
