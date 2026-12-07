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
    assertEquals("`Shape` is asked in 3 members, all in its module; `areaTwice()` (a suggested name)",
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

  /** Way out: an isX() per subtype, asked from outside. No rule sees it: an open way out, in the record. */
  @Test
  void anIsXPerSubtypeAskedFromOutsideIsAnOpenWayOut() {
    String shapes = "package p; interface Shape { boolean isRound(); boolean isSquare(); }"
        + " class Round implements Shape { public boolean isRound() { return true; } public boolean isSquare() {"
        + " return false; } } class Square implements Shape { public boolean isRound() { return false; }"
        + " public boolean isSquare() { return true; } } class Star implements Shape { public boolean isRound() {"
        + " return false; } public boolean isSquare() { return false; } }";
    String askers = "package p; class Paint { int areaOf(Shape s) { return s.isRound() ? 1 : 2; }"
        + " int corners(Shape s) { return s.isSquare() ? 4 : 0; } }";
    assertEquals(List.of(), found(new FamilyAskedHasOperation(), shapes, askers));
    assertEquals(List.of(), found(new HierarchyAskedFromOutside(), shapes, askers));
  }
}
