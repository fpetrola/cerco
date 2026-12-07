package com.fpetrola.cerco.measure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.surface.ModulePath;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProfileMapTest {
  private static final ModulePath CORE = new ModulePath("core");
  private final Path root = Path.of("/project");

  private Profile profile(String... sources) {
    ProfileMap map = new ProfileMap(List.of("of", "from"));
    Project project = new Project();
    for (int i = 0; i < sources.length; i++) {
      ParsedFile file = new Parser().parse(new SourceFile(root, root.resolve("core/src/main/java/p/F" + i + ".java")),
          sources[i]);
      project.learn(file);
      map.visit(CORE, file);
    }
    project.markWhole();
    return map.of(CORE, project);
  }

  private static final String SHAPES = "package p; abstract class Shape { int size; abstract int area();"
      + " int twice() { return area() * 2; } }";
  private static final String KINDS = "package p; class Square extends Shape { int area() { return size * size; } }"
      + " class Circle extends Shape { int area() { return 3 * size; } }"
      + " class Dot extends Shape { int area() { if (size > 0) { return 1; } return 0; } }"
      + " class Big extends Square { int area() { return size; } }";

  @Test
  void countsAndSpreadsOfTheMethodsWithABody() {
    Profile profile = profile(SHAPES, KINDS);
    assertEquals(5, profile.methods());
    assertEquals(new Spread(1, 3, 3, 3, 3), profile.spread(Profile.Measured.STATEMENTS));
    assertEquals(new Spread(0, 1, 1, 1, 1), profile.spread(Profile.Measured.DECISIONS));
    assertEquals(80.0, profile.share(Share.NO_CONDITIONAL));
    assertEquals(2, profile.depth());
  }

  @Test
  void redefinitionsAndFamiliesAreToldWithTheProject() {
    Profile profile = profile(SHAPES, KINDS);
    assertEquals(80.0, profile.share(Share.REDEFINES));
    assertEquals(80.0, profile.share(Share.IN_FAMILIES));
    assertEquals(Optional.empty(), profile.redefinitionsPerTypeDecision());
    assertEquals(100.0, profile.share(Share.USES_OBJECT));
  }

  @Test
  void typeDecisionsOutsideEqualsAndTheirRatio() {
    Profile profile = profile("package p; class A { int k; boolean equals(Object o) { return o instanceof A; }"
        + " int f(Object o) { return o instanceof String ? 1 : ((Number) o).intValue(); } }");
    assertEquals(50.0, profile.share(Share.TYPE_DECISIONS));
    assertEquals(Optional.of(0.0), profile.redefinitionsPerTypeDecision());
  }

  @Test
  void forwardsWalksDataAndStaticsByPrefix() {
    Profile profile = profile("package p; import java.util.*; class A { List<String> xs; Bean b;"
        + " int size() { return xs.size(); } int more() { return size(); }"
        + " void each() { xs.forEach(System.out::println); } void loop() { for (String x : xs) { x.trim(); } }"
        + " static String ofText(String s) { return s; } static A fromNothing() { return new A(); } }"
        + " class Bean { int a; int getA() { return a; } void setA(int a) { this.a = a; } }");
    assertEquals(100.0 / 3, profile.share(Share.FORWARD_FIELD), 0.001);
    assertEquals(100.0 / 6, profile.share(Share.FORWARD_SELF), 0.001);
    assertEquals(50.0, profile.share(Share.HANDED_WALKS));
    assertEquals(50.0, profile.share(Share.ONLY_DATA));
    assertEquals(1, profile.prefixOnly());
    assertEquals(new Spread(0, 0, 0, 0, 0), profile.spread(Profile.Measured.CONSTRUCTOR_PARAMETERS));
  }

  @Test
  void anEmptyModuleDividesByNothing() {
    Profile profile = profile();
    assertEquals(0, profile.methods());
    assertEquals(0.0, profile.share(Share.USES_OBJECT));
    assertEquals(0, profile.depth());
  }
}
