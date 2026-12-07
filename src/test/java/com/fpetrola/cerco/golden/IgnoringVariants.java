package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.measure.Handed;
import com.fpetrola.cerco.measure.MethodShape;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Body;
import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiPredicate;

/**
 * The variants of method-ignores-its-object with the types of the parameters resolved by imports (paso 2, F3):
 * unit (method or type) x floor (1, 2 per type) x denominator (counted methods, all methods, none) x condition (a
 * parameter of a project type; that, sent a message; a project type also as a type argument). Test code: it measures.
 */
final class IgnoringVariants {
  private static final Map<String, BiPredicate<Handed, MethodDeclaration>> CONDITIONS = new java.util.LinkedHashMap<>();

  static {
    CONDITIONS.put("resolved", (handed, method) -> !handed.ofTheProject().isEmpty());
    CONDITIONS.put("messaged", (handed, method) -> handed.workedOn(handed.ofTheProject()).isPresent());
    CONDITIONS.put("generic", (handed, method) -> !handed.holdingTheProject().isEmpty());
    CONDITIONS.put("used", (handed, method) -> !handed.used().isEmpty() && handed.target().isPresent());
  }

  /** One ignoring method of a type, and how its type counts. */
  private record Site(String type, String method, String target, Handed handed, MethodDeclaration declared,
      int counted, int all) {
  }

  private final List<Site> sites = new ArrayList<>();
  final Map<String, Integer> outside = new TreeMap<>();

  void read(ParsedFile file, Project project) {
    file.unit().ifPresent(unit -> unit.findAll(TypeDeclaration.class).forEach(type -> read(unit, type, project)));
  }

  private void read(CompilationUnit unit, TypeDeclaration<?> type, Project project) {
    if (type.isAnnotationDeclaration() || type.isClassOrInterfaceDeclaration()
        && type.asClassOrInterfaceDeclaration().isInterface()) {
      return;
    }
    List<MethodDeclaration> all = type.getMethods();
    List<MethodDeclaration> counted = all.stream().filter(method -> !method.isStatic()
        && !method.isAnnotationPresent("Override") && Body.of(method) == Body.OTHER).toList();
    String name = type.getFullyQualifiedName().orElse(type.getNameAsString());
    counted.stream().filter(method -> !new MethodShape(method).usesItsObject()).forEach(method -> {
      Handed handed = new Handed(method, unit, project);
      String target = handed.workedOn(handed.ofTheProject()).map(Declared::name)
          .orElse(handed.target().map(only -> only.name() + "*").orElse("?"))
          + (handed.used().isEmpty() ? "" : " used");
      sites.add(new Site(name, method.getNameAsString() + "(" + method.getParameters().stream()
          .map(parameter -> parameter.getType().asString()).reduce((a, b) -> a + ", " + b).orElse("") + ")",
          target, handed, method, counted.size(), all.size()));
      if (handed.ofTheProject().isEmpty()) {
        handed.outside().ifPresent(origin -> outside.merge(origin.name(), 1, Integer::sum));
      }
    });
  }

  /** Every variant, one line each, with its sites when the unit is the method. */
  String report() {
    StringBuilder out = new StringBuilder();
    for (Map.Entry<String, BiPredicate<Handed, MethodDeclaration>> condition : CONDITIONS.entrySet()) {
      for (String denominator : List.of("counted", "all", "none")) {
        for (int floor : List.of(1, 2)) {
          List<Site> kept = kept(condition.getValue(), denominator, floor);
          long types = kept.stream().map(Site::type).distinct().count();
          out.append(String.format("  %-8s %-7s floor %d: %3d methods in %3d types%n", condition.getKey(),
              denominator, floor, kept.size(), types));
          if (floor == 1 && denominator.equals("none")) {
            kept.forEach(site -> out.append("      ").append(site.type()).append('.').append(site.method())
                .append(" -> ").append(site.target()).append('\n'));
          }
        }
      }
    }
    out.append("  ignoring with no project parameter, working on: ").append(outside).append('\n');
    return out.toString();
  }

  private List<Site> kept(BiPredicate<Handed, MethodDeclaration> condition, String denominator, int floor) {
    Map<String, List<Site>> byType = new TreeMap<>();
    sites.stream().filter(site -> condition.test(site.handed(), site.declared()))
        .forEach(site -> byType.computeIfAbsent(site.type(), k -> new ArrayList<>()).add(site));
    List<Site> kept = new ArrayList<>();
    byType.values().forEach(selected -> {
      Site first = selected.get(0);
      boolean share = switch (denominator) {
        case "counted" -> selected.size() * 10 > first.counted();
        case "all" -> selected.size() * 10 > first.all();
        default -> true;
      };
      if (share && selected.size() >= floor) {
        kept.addAll(selected);
      }
    });
    return kept;
  }
}
