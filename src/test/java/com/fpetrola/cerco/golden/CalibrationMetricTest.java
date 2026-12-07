package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Feed;
import com.fpetrola.cerco.engine.Generated;
import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.engine.Survey;
import com.fpetrola.cerco.engine.Survey.Surveyed;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.stmt.ExplicitConstructorInvocationStmt;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * The measuring harness of the calibration of the concept candidates (plan, F0): over cerco and over the projects
 * named by {@code -Dcerco.variants=dir,dir}, it surveys the three rules as {@code survey} does, a module per
 * {@code src/main/java} and the tests heard, and writes one file per project and rule into
 * {@code -Dcerco.calibration.out=dir}, a line per finding, sorted: {@code key TAB detail TAB reading}. Each phase
 * diffs its files against the previous phase's; {@code -Dcerco.calibration.rules=a,b} measures other rules instead.
 * Hidden directories, {@code target} and test resources are skipped: a worktree under {@code .claude} or a fixture
 * project is not part of the project. It asserts nothing and is left out of the default build.
 */
@Tag("metrics")
class CalibrationMetricTest {
  static final List<String> RULES = List.of("concept-as-primitive", "parameters-travel-together",
      "primitive-where-type-exists");

  @Test
  void findingsOfEachProjectOneByOne() throws IOException {
    Path out = Path.of(System.getProperty("cerco.calibration.out", "target/calibration"));
    List<String> ids = List.of(System.getProperty("cerco.calibration.rules", String.join(",", RULES)).split(","));
    List<Rule> rules = new RuleCatalog(Settings.DEFAULTS).toSurvey(ids);
    StringBuilder counts = new StringBuilder();
    List<Path> roots = roots();
    List<String> names = names(roots);
    for (int at = 0; at < roots.size(); at++) {
      Path root = roots.get(at);
      String name = names.get(at);
      List<Surveyed> modules = new Survey(rules).take(modules(root, "src/main/java"),
          sources(root, "src/test/java"));
      Files.createDirectories(out.resolve(name));
      counts.append(name);
      for (String rule : ids) {
        List<String> lines = modules.stream().flatMap(module -> module.of(rule).stream()).map(this::line)
            .sorted().toList();
        Files.write(out.resolve(name).resolve(rule + ".txt"), lines);
        counts.append(' ').append(rule).append('=').append(lines.size());
      }
      counts.append('\n');
    }
    System.out.print(counts);
  }

  /**
   * F4 of the calibration, measured without touching the rule: for each finding of the form (a) of
   * primitive-where-type-exists, how many parts the run has against the instance fields of the type it names, and
   * whether the type is a record or hands down nothing but accessors. Writes {@code <project>/coverage.txt}, a line per finding:
   * {@code key TAB parts/fields TAB record TAB hollow TAB v1 TAB v2 TAB v3}, where v1 is the run covers every field,
   * v2 every field but one, v3 the type is a record or hollow.
   */
  @Test
  void coverageOfTheRunsOfEachProject() throws IOException {
    Path out = Path.of(System.getProperty("cerco.calibration.out", "target/calibration"));
    List<Rule> rules = new RuleCatalog(Settings.DEFAULTS).toSurvey(List.of("primitive-where-type-exists"));
    List<Path> roots = roots();
    List<String> names = names(roots);
    for (int at = 0; at < roots.size(); at++) {
      Path root = roots.get(at);
      Map<String, List<SourceFile>> modules = modules(root, "src/main/java");
      Project project = new Project();
      new Feed(new Parser(), new Generated()).each(modules.values().stream().flatMap(List::stream).toList(),
          project::learn);
      project.markWhole();
      List<String> lines = new Survey(rules).take(modules, sources(root, "src/test/java")).stream()
          .flatMap(module -> module.of("primitive-where-type-exists").stream())
          .filter(finding -> finding.reading().filter(reading -> reading.model() == MissingModel
              .CONCEPT_WITHOUT_A_CLASS).isPresent()).map(finding -> coverage(finding, project)).sorted().toList();
      Files.createDirectories(out.resolve(names.get(at)));
      Files.write(out.resolve(names.get(at)).resolve("coverage.txt"), lines);
    }
  }

  /**
   * F8 of the calibration, a variant only measured: which findings of parameters-travel-together are constructors
   * that pass every part of their group on to {@code super(...)}. Writes {@code <project>/chain.txt}, a line per
   * finding: {@code key TAB chained}. Counting such a chain once, at its root, is the other answer to the open
   * question 1 of the plan.
   */
  @Test
  void chainsToSuperOfEachProject() throws IOException {
    Path out = Path.of(System.getProperty("cerco.calibration.out", "target/calibration"));
    List<Rule> rules = new RuleCatalog(Settings.DEFAULTS).toSurvey(List.of("parameters-travel-together"));
    List<Path> roots = roots();
    List<String> names = names(roots);
    for (int at = 0; at < roots.size(); at++) {
      Path root = roots.get(at);
      List<String> lines = new Survey(rules).take(modules(root, "src/main/java"), sources(root, "src/test/java"))
          .stream().flatMap(module -> module.of("parameters-travel-together").stream())
          .map(finding -> finding.key().text() + "\t" + chained(root, finding)).sorted().toList();
      Files.createDirectories(out.resolve(names.get(at)));
      Files.write(out.resolve(names.get(at)).resolve("chain.txt"), lines);
    }
  }

  private boolean chained(Path root, Finding finding) {
    String text = finding.key().text();
    List<String> group = List.of(text.substring(text.lastIndexOf('|') + 1).split(", "));
    return new Parser().parse(new SourceFile(root, root.resolve(finding.file()))).unit().stream()
        .flatMap(unit -> unit.findAll(ConstructorDeclaration.class, made -> made.getBegin().map(begin -> begin.line
            <= finding.line()).orElse(false) && made.getEnd().map(end -> end.line >= finding.line()).orElse(false))
            .stream()).findFirst().map(made -> passesOn(made, group)).orElse(false);
  }

  /** Whether the constructor hands every parameter of the group to super(...). */
  private static boolean passesOn(ConstructorDeclaration made, List<String> group) {
    List<String> parts = made.getParameters().stream().filter(parameter -> group.contains(parameter.getType()
        .asString()) || group.contains(parameter.getType().asString() + " " + parameter.getNameAsString()))
        .map(parameter -> parameter.getNameAsString()).toList();
    return made.getBody().findAll(ExplicitConstructorInvocationStmt.class, call -> !call.isThis()).stream()
        .anyMatch(call -> call.getArguments().stream().map(Object::toString).toList().containsAll(parts));
  }

  private String coverage(Finding finding, Project project) {
    String text = finding.key().text();
    Declared type = project.everything().stream().filter(one -> one.qualified().equals(text.substring(text
        .lastIndexOf('|') + 1))).findFirst().orElseThrow();
    String run = finding.detail().substring(1, finding.detail().indexOf('`', 1));
    long parts = type.fields().keySet().stream().filter(name -> !type.constants().contains(name)).filter(name -> Pattern.compile("(^|\\s)" + Pattern.quote(name)
        + "(,|$)").matcher(run).find()).count();
    int fields = type.instanceFields();
    return String.join("\t", text, parts + "/" + fields, "" + type.isRecord(), "" + type.hollow(), "" + (parts
        == fields), "" + (parts >= fields - 1), "" + (type.isRecord() || type.hollow()));
  }

  private String line(Finding finding) {
    return flat(finding.key().text()) + "\t" + flat(finding.detail()) + "\t"
        + finding.reading().map(reading -> flat(reading.line())).orElse("-");
  }

  private static String flat(String text) {
    return text.replace('\t', ' ').replace('\n', ' ');
  }

  private static List<Path> roots() {
    return Stream.concat(Stream.of(Path.of("").toAbsolutePath()), Stream.of(System.getProperty("cerco.variants", "")
        .split(",")).filter(dir -> !dir.isBlank()).map(dir -> Path.of(dir).toAbsolutePath())).toList();
  }

  /**
   * The name a project's files are written under: its directory's, or, for a module surveyed alone (its parent is a
   * Maven project, as oozx's emulator and machine), the parent's and its own. Two roots by the same name would
   * overwrite each other's files: that stops the run.
   */
  private static List<String> names(List<Path> roots) {
    List<String> names = roots.stream().map(root -> Files.isRegularFile(root.getParent().resolve("pom.xml"))
        ? root.getParent().getFileName() + "-" + root.getFileName() : root.getFileName().toString()).toList();
    if (new HashSet<>(names).size() < names.size()) {
      throw new IllegalStateException("two projects would write under the same name: " + names);
    }
    return names;
  }

  private static Map<String, List<SourceFile>> modules(Path root, String kind) throws IOException {
    Map<String, List<SourceFile>> modules = new LinkedHashMap<>();
    for (Path dir : dirs(root, kind)) {
      Path module = dir.getParent().getParent().getParent();
      modules.put(root.relativize(module).toString(), new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
          .under(List.of(dir)));
    }
    return modules;
  }

  private static List<SourceFile> sources(Path root, String kind) throws IOException {
    return new SourceTree(root, Settings.DEFAULTS.generatedGlobs()).under(dirs(root, kind));
  }

  private static List<Path> dirs(Path root, String kind) throws IOException {
    List<Path> found = new ArrayList<>();
    Files.walkFileTree(root, new SimpleFileVisitor<>() {
      @Override
      public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
        if (dir.endsWith(Path.of(kind))) {
          found.add(dir);
          return FileVisitResult.SKIP_SUBTREE;
        }
        return dir.equals(root) || counted(dir.getFileName().toString()) ? FileVisitResult.CONTINUE
            : FileVisitResult.SKIP_SUBTREE;
      }
    });
    found.sort(null);
    return found;
  }

  /** Not a hidden directory, a build's output, or what a module keeps beside its sources (test fixtures). */
  private static boolean counted(String directory) {
    return !directory.startsWith(".") && !directory.equals("target") && !directory.equals("resources");
  }
}
