package com.fpetrola.cerco.project;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.SourceFile;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The types of the index that fit a group of names or a concept (plan, paso 2, F2 and D7). */
class FittingTest {
  private final Path root = Path.of("/project");

  private Project project(String... sources) {
    Project project = new Project();
    for (int i = 0; i < sources.length; i++) {
      project.learn(new Parser().parse(new SourceFile(root, root.resolve("src/main/java/p/F" + i + ".java")),
          sources[i]));
    }
    project.markWhole();
    return project;
  }

  private Fitting of(String... sources) {
    return new Fitting(project(sources));
  }

  private List<String> names(List<Declared> types) {
    return types.stream().map(Declared::qualified).toList();
  }

  @Test
  void theTypeWhosePartsAreExactlyTheNamesComesBeforeANineFieldOneThatAlsoHoldsThem() {
    Fitting fitting = of("package p; class Board { int column; int row; int a; int b; int c; int d; int e; int f;"
        + " int g; }", "package p; record Point(int column, int row) {}", "package p; class Cell { int row; }");
    assertEquals(List.of("p.Point", "p.Board"), names(fitting.holding(Set.of("column", "row"))));
  }

  @Test
  void aPartOfAProjectTypeIsHeldByItsTypeWhateverItsName() {
    Fitting fitting = of("package p; class Grid {} record Cell(Grid grid, int row, int column) {}",
        "package p; record Spot(int row, int column) {}");
    assertEquals(List.of("p.Cell"), names(fitting.holding(Set.of("row", "column"), Set.of("Grid"))));
    assertEquals(List.of(), names(fitting.holding(Set.of(), Set.of())));
  }

  @Test
  void atMostThreeFitInAnOrderThatDoesNotChange() {
    Fitting fitting = of("package p; record D(int column, int row, int z) {}", "package p; record C(int column,"
        + " int row, int z) {}", "package p; class B { int column; int row; int x; int y; }",
        "package p; record A(int column, int row, int w) {}", "package q; record A(int column, int row, int w) {}");
    assertEquals(List.of("p.A", "q.A", "p.C"), names(fitting.holding(Set.of("column", "row"))));
  }

  /** Calibration F3: with as many fields, the value wins over the type that does something with them. */
  @Test
  void withAsManyFieldsARecordComesFirstThenATypeWithoutOperationsThenByName() {
    Fitting fitting = of("package p; class MoveWindow { int columns; int rows; void run() {} }",
        "package p; record TextSize(int columns, int rows) {}");
    assertEquals(List.of("p.TextSize", "p.MoveWindow"), names(fitting.holding(Set.of("columns", "rows"))));
    Fitting plain = of("package p; class MoveWindow { int columns; int rows; void run() {} }",
        "package p; class Size { int columns; int rows; int getColumns() { return columns; } }",
        "package p; record Area(int columns, int rows) {}");
    assertEquals(List.of("p.Area", "p.Size", "p.MoveWindow"), names(plain.holding(Set.of("columns", "rows"))));
  }

  /** Calibration F4 review: the static fields Declared now keeps as constants never make a class an enum. */
  @Test
  void theStaticFieldsOfClassesAndRecordsAreNoEnumConstants() {
    Project project = project("package p; class Colors { static final int RED = 1; static final int GREEN = 2; }",
        "package p; record Paint(int a) { static final int RED = 0; static final int GREEN = 1; }",
        "package p; enum Color { RED, GREEN }");
    assertEquals(List.of("p.Color"), names(project.enumsWith(Set.of("RED", "GREEN"))));
    assertEquals(List.of("RED", "GREEN"), project.everything().stream().filter(type -> type.name().equals("Colors"))
        .findFirst().orElseThrow().constants());
  }

  @Test
  void noNamesFitNothing() {
    assertEquals(List.of(), names(of("package p; record Point(int column, int row) {}").holding(Set.of())));
  }

  @Test
  void aConceptNamesTheTypeItIsWithOrWithoutItsSuffix() {
    Fitting fitting = of("package p; interface Rule {}", "package p; class Game {}", "package p; class Board {}",
        "package p; import java.io.File; class Uses { File file; }");
    assertEquals(List.of("p.Rule"), names(fitting.named("rule")));
    assertEquals(List.of("p.Rule"), names(fitting.named("ruleId")));
    assertEquals(List.of("p.Game"), names(fitting.named("gameName")));
    assertEquals(List.of("p.Board"), names(fitting.named("boardKey")));
    assertEquals(List.of(), names(fitting.named("filePath")), "a library type is no fit");
    assertEquals(List.of(), names(fitting.named("id")));
  }

  @Test
  void theWholeWordComesBeforeItsStem() {
    Fitting fitting = of("package p; class Rule {}", "package p; class RuleId {}");
    assertEquals(List.of("p.RuleId", "p.Rule"), names(fitting.named("ruleId")));
  }

  @Test
  void aConceptWordKnowsItsStemAndItsType() {
    assertEquals(List.of("rule", "Rule", "code", "Code"), List.of(new ConceptWord("ruleCode").stem(),
        new ConceptWord("ruleCode").typeName(), new ConceptWord("code").stem(), new ConceptWord("code").typeName()));
  }

  @Test
  void theVisitorsAFamilyAcceptsAreThoseOfTheProject() {
    Project project = project("package p; interface Ref { void accept(RefVisitor v); } class Reg implements Ref {"
        + " public void accept(RefVisitor v) {} }");
    assertEquals(Set.of("RefVisitor"), new Fitting(project).visitors(project.family("Reg")));
  }
}
