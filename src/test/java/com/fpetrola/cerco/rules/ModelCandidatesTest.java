package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The candidates of the second step of the grammar, the rules that ask for a model (F6-F11), each on its shape. */
class ModelCandidatesTest {
  private final Snippets snippets = new Snippets();

  private List<Finding> found(Rule rule, String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(rule, files);
  }

  private List<Finding> inModules(Rule rule, String... pathsAndSources) {
    List<ParsedFile> files = new ArrayList<>();
    for (int i = 0; i < pathsAndSources.length; i += 2) {
      files.add(snippets.parse(pathsAndSources[i], pathsAndSources[i + 1]));
    }
    return new WholeProjectTrial().of(rule, files);
  }

  static final String SHAPES = "package p; interface Shape {} class Round implements Shape {}"
      + " class Square implements Shape {} class Star implements Shape {}";
  static final String ASKERS = "package p; class Paint { int areaOf(Shape s) { return s instanceof Round ? 1 : 2; }"
      + " int areaTwice(Shape s) { if (s instanceof Square) { return 4; } return ((Star) s).hashCode(); } }"
      + " class Draw { int corners(Shape s) { return s instanceof Square ? 4 : 0; } }";

  @Test
  void aFamilyAskedFromTwoMembersOutsideItLacksAnOperationNamedByWhoAsksMost() {
    List<Finding> found = found(new FamilyAskedHasOperation(), SHAPES, ASKERS);
    assertEquals(1, found.size(), found.toString());
    assertEquals("src/main/java/p/F0.java|p.Shape", found.get(0).key().text());
    assertEquals("`Shape` (3 subtypes) is asked its type in 3 members outside it: p.Draw.corners(Shape),"
        + " p.Paint.areaOf(Shape), p.Paint.areaTwice(Shape)", found.get(0).detail());
    assertEquals("`Shape` is asked in 3 members, all in its module; `area()` (a suggested name)",
        found.get(0).reading().orElseThrow().because());
  }

  @Test
  void aFamilyThatAcceptsAVisitorIsToldToAddTheCaseThere() {
    List<Finding> found = found(new FamilyAskedHasOperation(), "package p; interface Shape { void accept(Look l); }"
        + " class Round implements Shape { public void accept(Look l) { l.visit(this); } }"
        + " class Square implements Shape { public void accept(Look l) { l.visit(this); } }"
        + " class Star implements Shape { public void accept(Look l) { l.visit(this); } }"
        + " interface Look { void visit(Round r); void visit(Square s); void visit(Star s); }", ASKERS);
    assertTrue(found.get(0).reading().orElseThrow().because().endsWith("; it already accepts `Look { void visit(Round"
        + " r); void visit(Square s); void visit(Star s...`: add the case there"), found.get(0).reading().toString());
  }

  @Test
  void askedFromAnotherModuleItIsAVisitor() {
    List<Finding> found = inModules(new FamilyAskedHasOperation(), "core/src/main/java/p/Shape.java", SHAPES,
        "ui/src/main/java/p/Paint.java", ASKERS);
    assertEquals("`Shape` is asked in 3 members, some from module `ui`",
        found.get(0).reading().orElseThrow().because());
    assertEquals("a visitor the family accepts, one visit per subtype; each asking member becomes one visitor",
        found.get(0).reading().orElseThrow().then());
  }

  @Test
  void twoSubtypesOneMemberTestsInsideTheFamilyEqualsAndLibraryTypesAreNoFinding() {
    assertEquals(List.of(), found(new FamilyAskedHasOperation(), "package p; interface Shape {}"
        + " class Round implements Shape {} class Square implements Shape {}", ASKERS.replace("Star", "Round")));
    assertEquals(List.of(), found(new FamilyAskedHasOperation(), SHAPES,
        "package p; class Paint { int areaOf(Shape s) { return s instanceof Round ? 1 : s instanceof Star ? 2 : 3; } }"));
    assertEquals(List.of(), found(new FamilyAskedHasOperation(), SHAPES.replace("class Star implements Shape {}",
        "class Star implements Shape { boolean near(Shape s) { return s instanceof Round; }"
            + " int f(Shape s) { return s instanceof Square ? 1 : 0; }"
            + " public boolean equals(Object o) { return o instanceof Star; } }"),
        "package p; class Use { boolean a(Object o) { return o instanceof String; }"
            + " boolean b(Object o) { return o instanceof Integer; } }"));
  }

  /**
   * Way out: an isX() per subtype asked from outside. family-asked-has-operation does not see it; hollow-abstraction (F11)
   * does, when the root offers only those accessors.
   */
  @Test
  void anIsXPerSubtypeAskedFromOutsideFallsToHollowAbstraction() {
    String shapes = "package p; interface Shape { boolean isRound(); boolean isSquare(); }"
        + " class Round implements Shape { public boolean isRound() { return true; } public boolean isSquare() {"
        + " return false; } } class Square implements Shape { public boolean isRound() { return false; }"
        + " public boolean isSquare() { return true; } } class Star implements Shape { public boolean isRound() {"
        + " return false; } public boolean isSquare() { return false; } }";
    String askers = "package p; class Paint { int areaOf(Shape s) { return s.isRound() ? 1 : 2; }"
        + " int corners(Shape s) { return s.isSquare() ? 4 : 0; } }";
    assertEquals(List.of(), found(new FamilyAskedHasOperation(), shapes, askers));
    assertEquals(1, found(new HollowAbstraction(), shapes, askers).size());
  }

  static final String VISITED = "package p; interface Shape { void accept(Look l); }"
      + " class Round implements Shape { public void accept(Look l) { l.visit(this); } }"
      + " class Square implements Shape { public void accept(Look l) { l.visit(this); } }"
      + " class Star implements Shape { public void accept(Look l) { l.visit(this); } }";

  @Test
  void aVisitorThatLeavesVisitsEmptyByDefaultIsNotTotal() {
    List<Finding> found = found(new TotalVisitor(), VISITED, "package p; interface Look { void visit(Round r);"
        + " default void visit(Square s) {} default void visit(Star s) {} }");
    assertEquals(1, found.size(), found.toString());
    assertEquals("src/main/java/p/F1.java|p.Look", found.get(0).key().text());
    assertEquals("`Look` leaves 2 of its 3 visits empty by default: visit(Square), visit(Star)",
        found.get(0).detail());
    assertEquals("a subtype added to `Shape` or a visitor that forgets one compiles and does nothing",
        found.get(0).reading().orElseThrow().because());
  }

  @Test
  void aDefaultThatDoesSomethingOrDelegatesAndAnInterfaceThatVisitsNothingAreNoFinding() {
    assertEquals(List.of(), found(new TotalVisitor(), VISITED, "package p; interface Look { void visit(Round r);"
        + " default void visit(Square s) { visit((Round) null); } default void visit(Star s) {"
        + " System.out.println(s); } }"));
    assertEquals(List.of(), found(new TotalVisitor(), VISITED.replace("Look l", "Object l").replace("l.visit(this)",
        ""), "package p; interface Look { default void visit(Round r) {} default void visit(Square s) {} }"));
    assertEquals(List.of(), found(new TotalVisitor(), VISITED, "package p; interface Look { void visit(Round r);"
        + " void visit(Square s); void visit(Star s); } interface Hook { default void on(String s) {}"
        + " default void off(String s) {} }"));
  }

  /** Way out: an abstract adapter with the same empty bodies. Seen by no rule: an open way out, in the record. */
  @Test
  void anAdapterWithTheSameEmptyBodiesIsAnOpenWayOut() {
    String source = "package p; interface Look { void visit(Round r); void visit(Square s); void visit(Star s); }"
        + " abstract class LookAdapter implements Look { public void visit(Round r) {}"
        + " public void visit(Square s) {} public void visit(Star s) {} }"
        + " class Area extends LookAdapter { public void visit(Round r) { System.out.println(r); } }";
    assertEquals(List.of(), found(new TotalVisitor(), VISITED, source));
    assertEquals(List.of(), found(new OverriddenToNothing(), VISITED, source));
    assertEquals(List.of(), found(new RefusedInTheRoot(), VISITED, source));
  }

  static final String RULES = "package p; class Gate { public void judge(String rule, int limit) {"
      + " System.out.println(rule + limit); } void keep(String rule) { if (rule.isEmpty() || rule.equals(\"x\")) {"
      + " return; } } } class Ledger { Ledger(String rule) { } void count(String rule) { } }"
      + " class Report { void show(String rule) { System.out.println(\"[\" + rule + \"]\"); } }";

  @Test
  void aConceptInFourSignaturesOfThreeTypesIsOneFindingPerSignature() {
    List<Finding> found = found(new ConceptAsPrimitive(), RULES);
    assertEquals(5, found.size(), found.toString());
    assertEquals("src/main/java/p/F0.java|p.Gate.judge(String, int)|String rule", found.get(0).key().text());
    assertEquals("`String rule` in p.Gate.judge(String, int): it travels in 5 signatures of 3 types"
        + " (p.Gate.judge(String, int), p.Gate.keep(String), p.Ledger.Ledger(String) and 2 more), and 2 operations"
        + " are done on it (2 concatenation)", found.get(0).detail());
    assertEquals("`String rule` travels in 5 signatures; `Rule` (a suggested name)",
        found.get(0).reading().orElseThrow().because());
  }

  @Test
  void threeSignaturesTwoTypesPrivateOverridesGenericNamesAndOtherTypesAreNoFinding() {
    assertEquals(List.of(), found(new ConceptAsPrimitive(), "package p; class A { void a(String rule) { }"
        + " void b(String rule) { } } class B { void c(String rule) { } void d(String rule) { } }"));
    assertEquals(List.of(), found(new ConceptAsPrimitive(), "package p; class A { void a(String rule) { } }"
        + " class B { void c(String rule) { } } class C { private void d(String rule) { }"
        + " @Override public String toString() { return \"\"; } } interface I { void e(String rule); }"
        + " class D implements I { @Override public void e(String rule) { } }"));
    assertEquals(List.of(), found(new ConceptAsPrimitive(), RULES.replace("rule", "value")));
    assertEquals(List.of(), found(new ConceptAsPrimitive(), RULES.replace("String rule", "Object rule")));
  }

  /** Way out: create the type and keep passing the primitive. Still red, and the reading names the type. */
  @Test
  void theTypeCreatedButThePrimitiveStillPassedIsStillRed() {
    assertEquals(5, found(new ConceptAsPrimitive(), RULES, "package p; final class Rule {"
        + " private final String text; Rule(String text) { this.text = text; } }").size());
  }

  /**
   * Way out: a mute record that only keeps the primitive, taken apart in each body. Not this rule's, nor
   * data-without-behaviour's; method-ignores-its-object (candidate) sees the methods that take it apart when they
   * use nothing of their own object.
   */
  @Test
  void aMuteRecordTakenApartInEachBodyFallsToMethodIgnoresItsObject() {
    String source = "package p; record Rule(String text) {} class Gate { public void judge(Rule rule, int limit) {"
        + " System.out.println(rule.text() + limit); } void keep(Rule rule) { if (rule.text().isEmpty()) { return; } } }"
        + " class Ledger { Ledger(Rule rule) { } void count(Rule rule) { System.out.println(rule.text().length()); } }"
        + " class Report { void show(Rule rule) { System.out.println(\"[\" + rule.text() + \"]\"); } }";
    assertEquals(List.of(), found(new ConceptAsPrimitive(), source));
    assertEquals(List.of(), found(new DataWithoutBehaviour(), source));
    assertEquals(3, found(new MethodIgnoresItsObject(), source).size());
  }

  static final String TRAVELLERS = "package p; class Grid {} class Board { void put(int row, int column, Grid grid) { }"
      + " void take(Grid where, int column, int row, String why) { } void take(int row, int column, Grid grid,"
      + " long at) { } } class Paint { void dot(int column, Grid g, int row, String why) { } }";

  @Test
  void aGroupCarriedByThreeMethodsOfTwoTypesIsOneFindingPerMethodWithTheLargestGroup() {
    List<Finding> found = found(new ParametersTravelTogether(), TRAVELLERS);
    assertEquals(4, found.size(), found.toString());
    assertEquals("`Grid, int column, int row` travel together in p.Board.put(int, int, Grid): 3 methods of 2 types"
        + " carry them: p.Board.put(int, int, Grid), p.Board.take(Grid, int, int, String),"
        + " p.Board.take(int, int, Grid, long) and 1 more", found.get(0).detail());
    assertTrue(found.get(1).detail().startsWith("`Grid, int column, int row` travel together in"
        + " p.Board.take(Grid, int, int, String): 3 methods of 2 types carry them: "), found.get(1).detail());
    assertEquals("src/main/java/p/F0.java|p.Board.put(int, int, Grid)|Grid, int column, int row",
        found.get(0).key().text());
    assertEquals("3 methods carry `Grid, int column, int row`; `GridContext` (a weak suggestion)",
        found.get(0).reading().orElseThrow().because());
  }

  @Test
  void whenFourTravelTheFourAreTheGroupNotFourTrios() {
    List<Finding> found = found(new ParametersTravelTogether(), "package p; class A { void a(int row, int column,"
        + " long at, String why) { } void b(String why, long at, int column, int row) { } } class B {"
        + " void c(int row, int column, long at, String why, int more) { } }");
    assertEquals(3, found.size(), found.toString());
    assertTrue(found.stream().allMatch(finding -> finding.detail().startsWith("`String why, int column, int row,"
        + " long at` travel together")), found.toString());
  }

  @Test
  void aTypeThatAlreadyHoldsThemIsNamed() {
    List<Finding> found = found(new ParametersTravelTogether(), TRAVELLERS,
        "package p; record Cell(Grid grid, int row, int column) {}");
    assertEquals("3 methods carry `Grid, int column, int row`; `Cell(Grid grid, int row, int column)` already holds"
        + " them: take it", found.get(0).reading().orElseThrow().because());
  }

  @Test
  void oneTypeTwoMethodsOverloadsAndAllGenericNamesAreNoFinding() {
    assertEquals(List.of(), found(new ParametersTravelTogether(), "package p; class A { void a(int row, int column,"
        + " long at) { } void b(int row, int column, long at) { } void c(int row, int column, long at) { } }"));
    assertEquals(List.of(), found(new ParametersTravelTogether(), "package p; class A { void a(int row, int column,"
        + " long at) { } void a(long at, int row, int column) { } } class B { void b(int row, int column, long at) {"
        + " } }"));
    assertEquals(List.of(), found(new ParametersTravelTogether(), "package p; interface I { void a(int row,"
        + " int column, long at); } class A implements I { @Override public void a(int row, int column, long at) { } }"
        + " class B implements I { @Override public void a(int row, int column, long at) { } }"));
    assertEquals(List.of(), found(new ParametersTravelTogether(), "package p; class A { void a(int x, int y, int i)"
        + " { } void b(int x, int y, int i) { } } class B { void c(int x, int y, int i) { } }"));
  }

  /**
   * One criterion for a signature decided elsewhere: the implementations of a project operation, with or without
   * @Override, count once where it is declared. Constructors inherit nothing: a chain of constructors of a family
   * counts each link (plan, r6), and the root of that family is never the type the reading suggests.
   */
  @Test
  void implementationsCountOnceAndAChainOfConstructorsCountsWithoutSuggestingItsRoot() {
    assertEquals(List.of(), found(new ParametersTravelTogether(), "package p; interface Scaler { int scale(int row,"
        + " int column, long at); } class A implements Scaler { public int scale(int row, int column, long at) {"
        + " return 1; } } class B implements Scaler { public int scale(int row, int column, long at) { return 2; } }"));
    List<Finding> declared = found(new ParametersTravelTogether(), "package p; interface Scaler { int scale(int row,"
        + " int column, long at); } class A implements Scaler { public int scale(int row, int column, long at) {"
        + " return 1; } } class B { int a(int row, int column, long at) { return 3; } } class C {"
        + " int c(long at, int row, int column) { return 4; } }");
    assertEquals(List.of("p.B.a(int, int, long)", "p.C.c(long, int, int)", "p.Scaler.scale(int, int, long)"),
        declared.stream().map(Finding::key).map(key -> key.text().split("\\|")[1]).sorted().toList());
    List<Finding> chain = found(new ParametersTravelTogether(), "package p; class Base { int row; int column; long at;"
        + " Base(int row, int column, long at) { } } class A extends Base { A(int row, int column, long at) {"
        + " super(row, column, at); } } class B extends Base { B(int row, int column, long at) { super(row, column,"
        + " at); } }");
    assertEquals(3, chain.size(), chain.toString());
    assertEquals("3 methods carry `int column, int row, long at`", chain.get(0).reading().orElseThrow().because());
    assertEquals(3, found(new ParametersTravelTogether(), "package p; interface Shown {} class A implements Shown {"
        + " A(int row, int column, long at) { } } class B implements Shown { B(int row, int column, long at) { } }"
        + " class C implements Shown { C(int row, int column, long at) { } }").size());
  }

  /**
   * Way out: a mute parameter object taken apart in each method. Neither unpacked-at-the-call nor
   * data-without-behaviour sees it; method-ignores-its-object (candidate) does, when those methods use nothing of
   * their own object.
   */
  @Test
  void aMuteParameterObjectTakenApartInEachMethodIsSeenElsewhere() {
    String source = "package p; class Grid {} record At(int row, int column, Grid grid) {} class Board {"
        + " void put(At at) { System.out.println(at.row() + at.column()); }"
        + " void take(At at) { System.out.println(at.grid() + \"\" + at.row()); } }"
        + " class Paint { void dot(At at) { System.out.println(at.column() * at.row()); } }";
    assertEquals(List.of(), found(new ParametersTravelTogether(), source));
    assertEquals(List.of(), found(new DataWithoutBehaviour(), source));
    assertEquals(List.of(), found(new UnpackedAtTheCall(), source));
    assertEquals(2, found(new MethodIgnoresItsObject(), source).size());
  }

  static final String POINT = "package p; record Point(int column, int row) {}";

  @Test
  void adjacentPartsOfAnExistingTypeAreAFindingThatNamesIt() {
    List<Finding> found = found(new PrimitiveWhereTypeExists(), POINT, "package p; class Paint {"
        + " void dot(String why, int column, int row) { } void far(int row, String why, int column) { } }");
    assertEquals(1, found.size(), found.toString());
    assertEquals("src/main/java/p/F1.java|p.Paint.dot(String, int, int)|p.Point", found.get(0).key().text());
    assertEquals("`int column, int row` in p.Paint.dot(String, int, int) are the parts of `Point`",
        found.get(0).detail());
    assertEquals("`Point(int column, int row)` already holds them: receive the whole",
        found.get(0).reading().orElseThrow().because());
  }

  /** Calibration F1: fields are no longer the parts of another type. */
  @Test
  void adjacentFieldsDoNotCount() {
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), POINT, "package p; class Cursor { int column;"
        + " int row; }"));
  }

  @Test
  void theTypeItselfItsNestedConstructorsAndFactoriesDoNotCount() {
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), "package p; record Point(int column, int row) {"
        + " Point moved(int column, int row) { return this; } static class Step { void by(int column, int row) { } } }",
        "package p; class Cell { Cell(int column, int row) { } static Cell at(int column, int row) { return null; } }"));
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), "package p; record Size(int x, int y) {}",
        "package p; class Paint { void dot(int x, int y) { } }"));
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), POINT, "package p; class Paint {"
        + " void dot(long column, int row) { } }"));
  }

  @Test
  void anIdOfAnExistingTypeInTwoPlacesIsAFinding() {
    List<Finding> found = found(new PrimitiveWhereTypeExists(), "package p; class Rule { }",
        "package p; class Gate { void judge(String ruleId) { } String ruleId; }");
    assertEquals(2, found.size(), found.toString());
    assertEquals("`String ruleId` in p.Gate.judge(String) names `Rule`, which exists; 2 places carry it",
        found.get(0).detail());
    assertEquals("`Rule` already exists: take it instead of the primitive",
        found.get(0).reading().orElseThrow().because());
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), "package p; class Rule { }",
        "package p; class Gate { void judge(String ruleId) { } }"));
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), "package p; class File { }",
        "package p; import java.io.File; class Gate { void a(String filePath) { } void b(String filePath) { } }"));
  }

  /** F8 and F10 on the same signature for the same concept (`ruleId` with `Rule`): F10 wins, the type exists. */
  @Test
  void whenTheTypeExistsASuffixedNameIsTheSecondRulesAndNotTheFirsts() {
    String ids = RULES.replace("rule", "ruleId");
    assertEquals(List.of(), found(new ConceptAsPrimitive(), ids, "package p; record Rule(String id, int weight) {}"));
    assertEquals(4, found(new PrimitiveWhereTypeExists(), ids,
        "package p; record Rule(String id, int weight) {}").size());
    assertEquals(5, found(new ConceptAsPrimitive(), ids).size());
  }

  /** Calibration F6: a Rule that keeps more than its id is the whole the id is a part of, not the concept. */
  @Test
  void whenTheTypeExistsTheReadingNamesItWithItsSignature() {
    List<Finding> found = found(new ConceptAsPrimitive(), RULES, "package p; record Rule(String id, int weight) {}");
    assertEquals("`String rule` travels in 5 signatures; `Rule(String id, int weight)` keeps more than it: it is a"
        + " part of that type; `RuleId` (a suggested name)", found.get(0).reading().orElseThrow().because());
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), RULES,
        "package p; record Rule(String id, int weight) {}"));
  }
}
