package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.measure.MethodShape;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.project.Body;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.rules.SentinelReturned;
import com.fpetrola.cerco.rules.WholeProjectTrial;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * The variants of the grammar's candidates the review asked to measure before deciding (F10), over cerco and over
 * the projects named by {@code -Dcerco.variants=dir,dir}. It asserts nothing and is left out of the default build:
 * {@code mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups= -Dtest=GrammarVariantsMetricTest}.
 */
@Tag("metrics")
class GrammarVariantsMetricTest {

  @Test
  void variantsOverEachProject() throws IOException {
    StringBuilder out = new StringBuilder();
    Stream.concat(Stream.of(Path.of("").toAbsolutePath()), Stream.of(System.getProperty("cerco.variants", "")
        .split(",")).filter(dir -> !dir.isBlank()).map(Path::of)).forEach(root -> out.append(report(root)));
    System.out.print(out);
  }

  /** F3 of the second grammar step: method-ignores-its-object with the parameters' types resolved by imports. */
  @Test
  void resolvedVariantsOverEachProject() {
    StringBuilder out = new StringBuilder();
    Stream.concat(Stream.of(Path.of("").toAbsolutePath()), Stream.of(System.getProperty("cerco.variants", "")
        .split(",")).filter(dir -> !dir.isBlank()).map(Path::of)).forEach(root -> {
          List<ParsedFile> main = parsed(root);
          Project project = new Project();
          main.forEach(project::learn);
          project.markWhole();
          IgnoringVariants variants = new IgnoringVariants();
          main.forEach(file -> variants.read(file, project));
          out.append("== ").append(root.getFileName()).append('\n').append(variants.report());
        });
    System.out.print(out);
  }

  private List<ParsedFile> parsed(Path root) {
    try (Stream<Path> dirs = Files.walk(root, 5)) {
      return new Parser().parseAll(new SourceTree(root, Settings.DEFAULTS.generatedGlobs()).under(dirs
          .filter(dir -> dir.endsWith(Path.of("src/main/java"))).toList()));
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private String report(Path root) {
    List<ParsedFile> main;
    try (Stream<Path> dirs = Files.walk(root, 5)) {
      main = new Parser().parseAll(new SourceTree(root, Settings.DEFAULTS.generatedGlobs()).under(dirs
          .filter(dir -> dir.endsWith(Path.of("src/main/java"))).toList()));
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
    Project project = new Project();
    main.forEach(project::learn);
    project.markWhole();
    int[] counts = new int[6];
    main.forEach(file -> file.unit().ifPresent(unit -> unit.findAll(ClassOrInterfaceDeclaration.class, one -> !one.isInterface()).forEach(type -> {
      List<MethodDeclaration> all = type.getMethods();
      List<MethodDeclaration> counted = all.stream().filter(method -> !method.isStatic()
          && !method.isAnnotationPresent("Override") && Body.of(method) == Body.OTHER).toList();
      List<MethodDeclaration> ignoring = counted.stream()
          .filter(method -> !new MethodShape(method).usesItsObject()).toList();
      long ours = ignoring.stream().filter(method -> method.getParameters().stream()
          .anyMatch(parameter -> project.declares(parameter.getType().asString().replaceAll("<.*", "")))).count();
      boolean tenth = !ignoring.isEmpty() && ignoring.size() * 10 > counted.size();
      counts[0] += tenth ? 1 : 0;
      counts[1] += tenth && ignoring.size() >= 2 ? 1 : 0;
      counts[2] += !ignoring.isEmpty() && ignoring.size() * 10 > all.size() ? 1 : 0;
      counts[3] += ours > 0 && ours * 10 > counted.size() ? 1 : 0;
      counts[4] += ours >= 2 && ours * 10 > all.size() ? 1 : 0;
      if (ours > 0 && ours * 10 > counted.size()) {
        System.out.println("  ours " + (ours >= 2 && ours * 10 > all.size() ? "floor2 " : "") + type.getNameAsString()
            + ": " + ignoring.stream().map(method -> method.getDeclarationAsString(false, false, true)).toList());
      }
    })));
    long sentinels = new WholeProjectTrial().of(new SentinelReturned(), main).size();
    return String.format("%s: method-ignores-its-object as is %d; floor of 2 %d; over all methods %d;"
        + " only methods taking a project type %d; that, floor 2 and over all %d; sentinel-returned %d%n",
        root.getFileName(), counts[0], counts[1], counts[2], counts[3], counts[4], sentinels);
  }
}
