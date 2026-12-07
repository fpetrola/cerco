package com.fpetrola.cerco.project;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.SourceFile;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** What the index knows for the rules of presence: parameter names, dispatch, abstract, permits, implementations. */
class ProjectShapesTest {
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

  private Operation operation(Project project, String type, String name) {
    return project.declared(type).orElseThrow().operations().stream().filter(one -> one.name().equals(name))
        .findFirst().orElseThrow();
  }

  private String typed(Operation operation) {
    return String.join(", ", java.util.stream.IntStream.range(0, operation.parameters().size())
        .mapToObj(i -> operation.parameters().get(i) + " " + operation.parameterNames().get(i)).toList());
  }

  @Test
  void anOperationKnowsTheNamesOfItsParametersBesideTheirTypes() {
    Project project = of("package p; class A { void move(int column, java.util.List<String> rows) {} }");
    Operation move = operation(project, "A", "move");
    assertEquals(List.of("int", "List"), move.parameters());
    assertEquals(List.of("column", "rows"), move.parameterNames());
  }

  @Test
  void anOperationKnowsHowACallToItIsDispatched() {
    Project project = of("package p; interface I { void a(); default void d() {} static void s() {} }",
        "package p; abstract class A implements I { abstract void b(); public void a() {} private void p() {}"
            + " static void t() {} private static void u() {} }");
    assertEquals(Dispatch.ABSTRACT, operation(project, "I", "a").dispatch());
    assertEquals(Dispatch.DEFAULT, operation(project, "I", "d").dispatch());
    assertEquals(Dispatch.STATIC, operation(project, "I", "s").dispatch());
    assertEquals(Dispatch.ABSTRACT, operation(project, "A", "b").dispatch());
    assertEquals(Dispatch.CONCRETE, operation(project, "A", "a").dispatch());
    assertEquals(Dispatch.PRIVATE, operation(project, "A", "p").dispatch());
    assertEquals(Dispatch.STATIC, operation(project, "A", "t").dispatch());
    assertEquals(Dispatch.PRIVATE, operation(project, "A", "u").dispatch());
  }

  @Test
  void aRecordAnswersItsPartsWithConcreteOperationsThatTakeNothing() {
    Project project = of("package p; record Point(int column, int row) {}");
    Operation column = operation(project, "Point", "column");
    assertEquals(Dispatch.CONCRETE, column.dispatch());
    assertEquals(List.of(), column.parameterNames());
  }

  @Test
  void aTypeKnowsWhetherItIsAbstractAndWhatItPermits() {
    Project project = of("package p; sealed interface Shape permits Round, Square {}",
        "package p; record Round() implements Shape {}", "package p; final class Square implements Shape {}",
        "package p; abstract sealed class Base permits Leaf {}", "package p; final class Leaf extends Base {}",
        "package p; class Plain { static class Inner {} }");
    assertTrue(project.declared("Shape").orElseThrow().isAbstract());
    assertTrue(project.declared("Base").orElseThrow().isAbstract());
    assertFalse(project.declared("Plain").orElseThrow().isAbstract());
    assertFalse(project.declared("Round").orElseThrow().isAbstract());
    assertEquals(List.of("Round", "Square"), project.declared("Shape").orElseThrow().permits());
    assertEquals(List.of("Leaf"), project.declared("Base").orElseThrow().permits());
    assertEquals(List.of(), project.declared("Plain").orElseThrow().permits());
    assertEquals("Inner", project.declared("Inner").orElseThrow().name());
    assertEquals("p.Plain.Inner", project.declared("Inner").orElseThrow().qualified());
  }

  @Test
  void theImplementationsOfATypeAreTheNonInterfacesBelowIt() {
    Project project = of("package p; interface Shape {}", "package p; interface Solid extends Shape {}",
        "package p; abstract class Base implements Solid {}", "package p; class Cube extends Base {}",
        "package p; record Round() implements Shape {}", "package p; interface Lonely {}");
    assertEquals(Set.of("Base", "Cube", "Round"), project.implementations("Shape"));
    assertEquals(Set.of(), project.implementations("Lonely"));
  }

  @Test
  void theSignaturesAreEveryNonPrivateOperationWithItsType() {
    Project project = of("package p; class A { void a(String rule) {} private void b(String rule) {}"
        + " static void c(int at) {} }", "package p; record R(int at) {}");
    assertEquals(List.of("A.a(String rule) src/main/java/p/F0.java", "A.c(int at) src/main/java/p/F0.java",
        "R.at() src/main/java/p/F1.java"), project.signatures().stream().map(offer -> offer.type().name() + "."
        + offer.operation().name() + "(" + typed(offer.operation()) + ") " + offer.type().file()).toList());
  }
}
