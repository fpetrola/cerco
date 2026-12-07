package com.fpetrola.cerco.project;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.SourceFile;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProjectInheritedTest {
  private final Path root = Path.of("/project");

  private Project of(String... sources) {
    Project project = new Project();
    for (int i = 0; i < sources.length; i++) {
      project.learn(new Parser().parse(new SourceFile(root, root.resolve("src/main/java/p/F" + i + ".java")),
          sources[i]));
    }
    project.markWhole();
    return project;
  }

  private Optional<String> above(Project project, String type, String operation, int arguments) {
    return project.inherited(type, operation, arguments).map(found -> found.type().name() + "." + found.operation()
        .name() + ":" + found.operation().body());
  }

  @Test
  void theNearestProjectTypeAboveThatDeclaresItAnswers() {
    Project project = of("package p; class A { void f() {} }", "package p; class B extends A { void f() { g(); } }",
        "package p; class C extends B { void f() {} }");
    assertEquals(Optional.of("B.f:OTHER"), above(project, "C", "f", 0));
  }

  @Test
  void anInterfaceAboveAnswersWithItsAbsentBody() {
    Project project = of("package p; interface I { int f(int x); }",
        "package p; class C implements I { public int f(int x) { return 1; } }");
    assertEquals(Optional.of("I.f:ABSENT"), above(project, "C", "f", 1));
  }

  @Test
  void anotherArityOrAPrivateOrStaticMethodIsNotInherited() {
    Project project = of("package p; class A { void f(int x) {} private void g() {} static void h() {} }",
        "package p; class C extends A { void f() {} void g() {} static void h() {} }");
    assertEquals(Optional.empty(), above(project, "C", "f", 0));
    assertEquals(Optional.empty(), above(project, "C", "g", 0));
    assertEquals(Optional.empty(), above(project, "C", "h", 0));
  }

  @Test
  void nothingAboveAnswersNothing() {
    assertEquals(Optional.empty(), above(of("package p; class C { void f() {} }"), "C", "f", 0));
  }

  @Test
  void aCycleOfSupertypesEnds() {
    Project project = of("package p; class A extends B { }", "package p; class B extends A { }");
    assertEquals(Optional.empty(), above(project, "A", "f", 0));
  }

  @Test
  void aLibrarySupertypeEndsItsBranch() {
    Project project = of("package p; class C extends java.util.ArrayList<String> implements I { }",
        "package p; interface I { default void clear() { } }");
    assertEquals(Optional.of("I.clear:EMPTY"), above(project, "C", "clear", 0));
  }

  @Test
  void aRecordsAccessorIsInheritableAndDoesSomething() {
    Project project = of("package p; record R(int size) { }");
    assertEquals(java.util.List.of("size:OTHER:true"), project.declared("R").orElseThrow().operations().stream()
        .map(one -> one.name() + ":" + one.body() + ":" + one.inheritable()).toList());
  }
}
