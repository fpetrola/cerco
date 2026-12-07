package com.fpetrola.cerco.measure;

import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * The mirror of one module: what its files measure, kept as a fact per method and per type with no tree, and told as
 * its profile at the end.
 */
final class ModuleMirror {
  private final List<MethodFact> methods = new ArrayList<>();
  private final List<TypeFact> types = new ArrayList<>();
  private final List<Integer> constructorParameters = new ArrayList<>();
  private final StaticEntrance entrance;
  private int prefixOnly;

  ModuleMirror(StaticEntrance entrance) {
    this.entrance = entrance;
  }

  void take(CompilationUnit unit) {
    for (TypeDeclaration<?> type : unit.findAll(TypeDeclaration.class)) {
      types.add(new TypeFact(type.getNameAsString(), extended(type), type.getMethods().size(),
          new TypeShape(type).fields(), new TypeShape(type).onlyData()));
      type.getMethods().stream().filter(method -> !method.isStatic() && method.getBody().isPresent())
          .forEach(method -> methods.add(MethodFact.of(type.getNameAsString(), method.getNameAsString(),
              new MethodShape(method), typeDecisions(method))));
      type.getConstructors().stream().map(ConstructorDeclaration::getParameters)
          .forEach(parameters -> constructorParameters.add(parameters.size()));
      prefixOnly += (int) type.getMethods().stream().filter(entrance::byPrefixOnly).count();
    }
  }

  /** Writes down, for the whole project, the class each of its types extends. */
  void extendsInto(Map<String, Optional<String>> extended) {
    types.forEach(type -> extended.putIfAbsent(type.name(), type.extended()));
  }

  Profile profile(Project project, Map<String, Optional<String>> extended) {
    Map<Profile.Measured, Spread> spreads = new EnumMap<>(Profile.Measured.class);
    spreads.put(Profile.Measured.STATEMENTS, spread(MethodFact.Count.STATEMENTS));
    spreads.put(Profile.Measured.DECISIONS, spread(MethodFact.Count.DECISIONS));
    spreads.put(Profile.Measured.PARAMETERS, spread(MethodFact.Count.PARAMETERS));
    spreads.put(Profile.Measured.NESTING, spread(MethodFact.Count.NESTING));
    spreads.put(Profile.Measured.CONSTRUCTOR_PARAMETERS, Spread.of(constructorParameters));
    spreads.put(Profile.Measured.TYPE_METHODS, Spread.of(types.stream().map(TypeFact::methods).toList()));
    spreads.put(Profile.Measured.TYPE_FIELDS, Spread.of(types.stream().map(TypeFact::fields).toList()));
    long redefines = methods.stream().filter(method -> project.inherited(method.type(), method.name(),
        method.count(MethodFact.Count.PARAMETERS)).isPresent()).count();
    long typeDecisions = sum(MethodFact.Count.TYPE_DECISIONS);
    int depth = types.stream().mapToInt(type -> depth(type.name(), extended)).max().orElse(0);
    return new Profile(methods.size(), spreads, depth, shares(redefines),
        Optional.of(typeDecisions).filter(count -> count > 0).map(count -> (double) redefines / count), prefixOnly);
  }

  private Map<Share, Double> shares(long redefines) {
    Set<String> families = families();
    long loops = sum(MethodFact.Count.LOOPS);
    long walks = sum(MethodFact.Count.WALKS);
    Map<Share, Double> shares = new EnumMap<>(Share.class);
    shares.put(Share.NO_CONDITIONAL, part(methods, method -> method.count(MethodFact.Count.CONDITIONALS) == 0));
    shares.put(Share.REDEFINES, percent(redefines, methods.size()));
    shares.put(Share.TYPE_DECISIONS, part(methods, method -> method.count(MethodFact.Count.TYPE_DECISIONS) > 0));
    shares.put(Share.IN_FAMILIES, part(methods, method -> families.contains(method.operation())));
    shares.put(Share.FORWARD_FIELD, part(methods, method -> method.forward() == MethodShape.Forward.FIELD));
    shares.put(Share.FORWARD_SELF, part(methods, method -> method.forward() == MethodShape.Forward.SELF));
    shares.put(Share.HANDED_WALKS, percent(walks, walks + loops));
    shares.put(Share.USES_OBJECT, part(methods, MethodFact::usesItsObject));
    shares.put(Share.ONLY_DATA, part(types, TypeFact::onlyData));
    return shares;
  }

  /** The operations implemented by three or more types of the module. */
  private Set<String> families() {
    return methods.stream().collect(Collectors.groupingBy(MethodFact::operation,
            Collectors.mapping(MethodFact::type, Collectors.toSet())))
        .entrySet().stream().filter(entry -> entry.getValue().size() >= 3).map(Map.Entry::getKey)
        .collect(Collectors.toSet());
  }

  /** How many classes of the project a type extends, one above the other. */
  private int depth(String type, Map<String, Optional<String>> extended) {
    Set<String> seen = new HashSet<>();
    Optional<String> above = extended.getOrDefault(type, Optional.empty());
    while (above.filter(extended::containsKey).filter(seen::add).isPresent()) {
      above = above.flatMap(extended::get);
    }
    return seen.size();
  }

  /** A type decision inside equals is the object protocol, not a dispatch. */
  private int typeDecisions(MethodDeclaration method) {
    return method.getNameAsString().equals("equals") ? 0 : new MethodShape(method).typeDecisions();
  }

  private Optional<String> extended(TypeDeclaration<?> type) {
    return type.toClassOrInterfaceDeclaration().filter(declared -> !declared.isInterface())
        .flatMap(declared -> declared.getExtendedTypes().getFirst()).map(ClassOrInterfaceType::getNameAsString);
  }

  private long sum(MethodFact.Count count) {
    return methods.stream().mapToLong(method -> method.count(count)).sum();
  }

  private <T> double part(List<T> all, Predicate<T> counted) {
    return percent(all.stream().filter(counted).count(), all.size());
  }

  private double percent(long part, long whole) {
    return whole == 0 ? 0 : part * 100.0 / whole;
  }

  private Spread spread(MethodFact.Count count) {
    return Spread.of(methods.stream().map(method -> method.count(count)).toList());
  }
}
