package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.engine.Survey;
import com.fpetrola.cerco.engine.Survey.Surveyed;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * The measuring harness of the calibration of the concept candidates (plan, F0): over cerco and over the projects
 * named by {@code -Dcerco.variants=dir,dir}, it surveys the three rules as {@code survey} does, a module per
 * {@code src/main/java} and the tests heard, and writes one file per project and rule into
 * {@code -Dcerco.calibration.out=dir}, a line per finding, sorted: {@code key TAB detail TAB reading}. Each phase
 * diffs its files against the previous phase's. Hidden directories, {@code target} and test resources are skipped:
 * a worktree under {@code .claude} or a fixture project is not part of the project. It asserts nothing and is left
 * out of the default build.
 */
@Tag("metrics")
class CalibrationMetricTest {
  static final List<String> RULES = List.of("concept-as-primitive", "parameters-travel-together",
      "primitive-where-type-exists");

  @Test
  void findingsOfEachProjectOneByOne() throws IOException {
    Path out = Path.of(System.getProperty("cerco.calibration.out", "target/calibration"));
    List<Rule> rules = new RuleCatalog(Settings.DEFAULTS).toSurvey(RULES);
    StringBuilder counts = new StringBuilder();
    for (Path root : roots()) {
      String name = name(root);
      List<Surveyed> modules = new Survey(rules).take(modules(root, "src/main/java"),
          sources(root, "src/test/java"));
      Files.createDirectories(out.resolve(name));
      counts.append(name);
      for (String rule : RULES) {
        List<String> lines = modules.stream().flatMap(module -> module.of(rule).stream()).map(this::line)
            .sorted().toList();
        Files.write(out.resolve(name).resolve(rule + ".txt"), lines);
        counts.append(' ').append(rule).append('=').append(lines.size());
      }
      counts.append('\n');
    }
    System.out.print(counts);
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

  /** cerco, chuin, guia; oozx's two halves as oozx-emulator and oozx-machine. */
  private static String name(Path root) {
    String last = root.getFileName().toString();
    return root.getParent() != null && root.getParent().getFileName().toString().equals("oozx") ? "oozx-" + last
        : last;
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
