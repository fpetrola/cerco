package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * The probes F0 of the second grammar step runs before writing any rule (plan, F0 step 3), over cerco and over the
 * projects named by {@code -Dcerco.variants=dir,dir}: (a) questions asked across methods, (b) primitives that
 * travel by name, (c) trios of parameters, (d) hollow interfaces, (e) empty default methods. It asserts nothing
 * and is left out of the default build:
 * {@code mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups= -Dtest=ModelProbesMetricTest}.
 */
@Tag("metrics")
class ModelProbesMetricTest {
  /** The proposed list of D6, written here until F2 fixes it as a constant of the rules. */
  static final Set<String> GENERIC = Set.of("value", "text", "name", "index", "id", "key", "count", "size", "length",
      "line", "message", "s", "i", "n", "x", "y", "offset", "start", "end");
  private static final Set<String> PRIMITIVES = Set.of("String", "int", "long");

  @Test
  void probesOverEachProject() {
    StringBuilder out = new StringBuilder();
    Stream.concat(Stream.of(Path.of("").toAbsolutePath()), Stream.of(System.getProperty("cerco.variants", "")
        .split(",")).filter(dir -> !dir.isBlank()).map(Path::of)).forEach(root -> out.append(report(root)));
    System.out.print(out);
  }

  private String report(Path root) {
    List<CompilationUnit> units = units(root);
    StringBuilder out = new StringBuilder("== " + root.getFileName() + " (" + units.size() + " files)\n");
    DiscriminatorProbe questions = new DiscriminatorProbe();
    units.forEach(unit -> unit.findAll(TypeDeclaration.class).forEach(questions::probe));
    out.append(String.format("(a) %d types; by discriminator (D5) %d in %d types (%.1f %%); by subject %d in %d types,"
        + " not given by state-asked %d in %d types (%.1f %%)%n", questions.types, questions.byDiscriminator.size(),
        questions.typesByDiscriminator.size(), percent(questions.typesByDiscriminator.size(), questions.types),
        questions.bySubject.size(), questions.typesBySubject.size(), questions.bySubjectNew.size(),
        questions.typesBySubjectNew.size(), percent(questions.typesBySubjectNew.size(), questions.types)));
    out.append(String.format("(a) in exactly 2 methods: by discriminator %d, by subject %d%n",
        questions.twoByDiscriminator, questions.twoBySubject));
    questions.byDiscriminator.forEach(line -> out.append("    d ").append(line).append('\n'));
    questions.bySubject.forEach(line -> out.append("    s ").append(line).append('\n'));
    concepts(units, out);
    trios(units, out);
    interfaces(units, out);
    return out.toString();
  }

  /** (b) (type, name) of `String`, `int`, `long` in 4+ non-private signatures of 3+ types. */
  private void concepts(List<CompilationUnit> units, StringBuilder out) {
    Map<String, List<String>> signatures = new TreeMap<>();
    callables(units).filter(callable -> !callable.isPrivate()).forEach(callable -> callable.getParameters().stream()
        .filter(parameter -> PRIMITIVES.contains(parameter.getType().asString()))
        .map(parameter -> parameter.getType().asString() + " " + parameter.getNameAsString()).distinct()
        .forEach(concept -> signatures.computeIfAbsent(concept, k -> new ArrayList<>()).add(owner(callable))));
    for (boolean generic : List.of(true, false)) {
      List<String> over = signatures.entrySet().stream().filter(entry -> entry.getValue().size() >= 4
          && new TreeSet<>(entry.getValue()).size() >= 3)
          .filter(entry -> generic || !GENERIC.contains(entry.getKey().split(" ")[1]))
          .sorted((a, b) -> b.getValue().size() - a.getValue().size())
          .map(entry -> entry.getKey() + " " + entry.getValue().size() + "/" + new TreeSet<>(entry.getValue()).size())
          .toList();
      int total = over.stream().mapToInt(line -> Integer.parseInt(line.split(" ")[2].split("/")[0])).sum();
      out.append(String.format("(b) %s generic names: %d concepts, %d signatures %s%n", generic ? "with" : "without",
          over.size(), total, over.subList(0, Math.min(8, over.size()))));
    }
  }

  /** (c) trios of (type, name) in methods of 3 to 9 parameters, in 3+ methods of 2+ types. */
  private void trios(List<CompilationUnit> units, StringBuilder out) {
    Map<String, Set<String>> carriers = new TreeMap<>();
    callables(units).filter(callable -> callable.getParameters().size() >= 3 && callable.getParameters().size() <= 9)
        .forEach(callable -> {
          List<String> parameters = callable.getParameters().stream()
              .map(parameter -> parameter.getType().asString() + " " + parameter.getNameAsString()).sorted().toList();
          String signature = owner(callable) + "#" + callable.getDeclarationAsString(false, false, false);
          for (int a = 0; a < parameters.size(); a++) {
            for (int b = a + 1; b < parameters.size(); b++) {
              for (int c = b + 1; c < parameters.size(); c++) {
                carriers.computeIfAbsent(parameters.get(a) + ", " + parameters.get(b) + ", " + parameters.get(c),
                    k -> new TreeSet<>()).add(signature);
              }
            }
          }
        });
    List<Map.Entry<String, Set<String>>> over = carriers.entrySet().stream().filter(entry -> entry.getValue().size()
        >= 3 && entry.getValue().stream().map(s -> s.split("#")[0]).distinct().count() >= 2).toList();
    Set<String> signatures = over.stream().flatMap(entry -> entry.getValue().stream()).collect(Collectors.toSet());
    out.append(String.format("(c) %d trios in %d signatures (%d trio-signature pairs, as r6 counted) %s%n",
        over.size(), signatures.size(), over.stream().mapToInt(entry -> entry.getValue().size()).sum(), over.stream()
        .sorted((a, b) -> b.getValue().size() - a.getValue().size()).limit(6)
        .map(entry -> entry.getKey() + " (" + entry.getValue().size() + ")").toList()));
  }

  /** (d) interfaces without operations or with only getters, by implementors; (e) empty default methods. */
  private void interfaces(List<CompilationUnit> units, StringBuilder out) {
    Map<String, Set<String>> implementors = new TreeMap<>();
    units.forEach(unit -> unit.findAll(TypeDeclaration.class).forEach(type -> implemented(type).forEach(name ->
        implementors.computeIfAbsent(name, k -> new TreeSet<>()).add(type.getNameAsString()))));
    List<String> hollow = new ArrayList<>();
    List<String> single = new ArrayList<>();
    List<String> empties = new ArrayList<>();
    units.forEach(unit -> unit.findAll(ClassOrInterfaceDeclaration.class, ClassOrInterfaceDeclaration::isInterface)
        .forEach(face -> {
          List<MethodDeclaration> abstracts = face.getMethods().stream()
              .filter(method -> method.getBody().isEmpty() && !method.isStatic()).toList();
          boolean getters = abstracts.stream().allMatch(method -> method.getParameters().isEmpty()
              && !method.getType().isVoidType());
          boolean noDefaults = face.getMethods().stream().allMatch(method -> method.getBody().isEmpty()
              || method.isStatic() || method.isPrivate());
          int below = implementors.getOrDefault(face.getNameAsString(), Set.of()).size();
          if (getters && noDefaults && face.getPermittedTypes().isEmpty() || abstracts.isEmpty() && noDefaults) {
            String line = face.getNameAsString() + (abstracts.isEmpty() ? " (empty)" : " (getters)") + " " + below;
            (below >= 2 ? hollow : below == 1 ? single : new ArrayList<String>()).add(line);
          }
          face.getMethods().stream().filter(method -> method.isDefault() && method.getBody()
              .map(body -> body.getStatements().isEmpty()).orElse(false))
              .forEach(method -> empties.add(face.getNameAsString() + "." + method.getNameAsString()));
        }));
    out.append(String.format("(d) hollow interfaces with 2+ implementors %d %s; left out by U1 (one implementor) %d%n",
        hollow.size(), hollow, single.size()));
    out.append(String.format("(e) empty default methods %d in %d interfaces %s%n", empties.size(), empties.stream()
        .map(e -> e.split("\\.")[0]).distinct().count(), empties.subList(0, Math.min(8, empties.size()))));
  }

  private static List<String> implemented(TypeDeclaration<?> type) {
    if (type instanceof NodeWithImplements<?> implementing && !(type instanceof ClassOrInterfaceDeclaration face
        && face.isInterface())) {
      return implementing.getImplementedTypes().stream().map(ClassOrInterfaceType::getNameAsString).toList();
    }
    return List.of();
  }

  private static Stream<CallableDeclaration<?>> callables(List<CompilationUnit> units) {
    return units.stream().flatMap(unit -> unit.findAll(CallableDeclaration.class).stream()
        .map(callable -> (CallableDeclaration<?>) callable));
  }

  private static String owner(CallableDeclaration<?> callable) {
    return callable.findAncestor(TypeDeclaration.class).map(type -> ((TypeDeclaration<?>) type)
        .getFullyQualifiedName().orElse(type.getNameAsString())).orElse("?");
  }

  private static double percent(int part, int whole) {
    return whole == 0 ? 0 : 100.0 * part / whole;
  }

  private static List<CompilationUnit> units(Path root) {
    List<ParsedFile> main;
    try (Stream<Path> dirs = Files.walk(root, 5)) {
      main = new Parser().parseAll(new SourceTree(root, Settings.DEFAULTS.generatedGlobs()).under(dirs
          .filter(dir -> dir.endsWith(Path.of("src/main/java"))).toList()));
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
    return main.stream().flatMap(file -> file.unit().stream()).toList();
  }
}
