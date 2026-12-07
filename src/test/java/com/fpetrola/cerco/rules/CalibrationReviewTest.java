package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Decisions the review of F5-F9 of the calibration asked to fix with a test. */
class CalibrationReviewTest {
  private final Snippets snippets = new Snippets();

  private List<String> keys(Rule rule, String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(rule, files).stream().map(finding -> finding.key().text()).toList();
  }

  private List<Finding> found(Rule rule, String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(rule, files);
  }

  /**
   * F8: when the largest group of a constructor is collaborators wired in, the constructor has no finding, not one
   * for a smaller group it shares with methods (oozx's TableBasedOpCodeDecoder). Measured both ways: trying the
   * smaller group re-keyed that constructor to a group of configuration, no better.
   */
  @Test
  void aConstructorWhoseLargestGroupIsWiringHasNoFindingForASmallerOne() {
    List<String> keys = keys(new ParametersTravelTogether(), "package p; class Factory {} class Memory {}"
        + " class Conditions {} class State {}", "package p; class Decoder { Decoder(State s, Conditions c, Factory f,"
        + " Memory m) { } } class Fetcher { Fetcher(Factory f, State s, Conditions c, Memory m) { } } class Cache {"
        + " Cache(Memory m, Factory f, Conditions c, State s) { } } class Tables { void fill(State s, Conditions c,"
        + " Memory m) { } void fold(State s, Conditions c, Memory m) { } }");
    assertEquals(List.of("src/main/java/p/F1.java|p.Tables.fill(State, Conditions, Memory)|Conditions, Memory, State",
        "src/main/java/p/F1.java|p.Tables.fold(State, Conditions, Memory)|Conditions, Memory, State"), keys);
  }

  /** F5 review: the corners of a segment travel; `x1, y1, x2, y2` are not generic names. */
  @Test
  void theCornersOfARectangleStillTravelTogether() {
    assertEquals(3, found(new ParametersTravelTogether(), "package p; class Canvas { void line(int x1, int y1,"
        + " int x2, int y2) { } void box(int x1, int y1, int x2, int y2) { } } class Clip { void to(int x1, int y1,"
        + " int x2, int y2) { } }").size());
  }

  /** F9 review: a sub-interface is no member that can take the behaviour; only classes count as the family's. */
  @Test
  void aFamilyCountsTheClassesBelowNotTheSubInterfaces() {
    String reader = "package p; class Reader { Mode mode; int a() { return mode.isRaw() ? 1 : 0; } int b() {"
        + " while (!mode.isRaw()) { return 2; } return 0; } int c() { if (mode.hasEcho() || mode.isRaw()) {"
        + " return 3; } return 0; } }";
    String before = "`mode` is never changed by a method and is tested in 3 methods; `ReaderStrategy` (a suggested"
        + " name)";
    assertEquals(before, found(new StateAskedThroughQueries(), reader, "package p; interface Mode { boolean isRaw();"
        + " boolean hasEcho(); } interface Quiet extends Mode {} class Raw implements Mode { public boolean isRaw() {"
        + " return true; } public boolean hasEcho() { return false; } }").get(0).reading().orElseThrow().because());
  }

  /** F10: a field whose type is written with its package (oozx writes them so) is still read against the family. */
  @Test
  void aFieldTypeWrittenWithItsPackageFindsItsFamily() {
    String reader = "package p; class Reader { p.Mode mode; int a() { return mode.isRaw() ? 1 : 0; } int b() {"
        + " while (!mode.isRaw()) { return 2; } return 0; } int c() { if (mode.hasEcho() || mode.isRaw()) {"
        + " return 3; } return 0; } }";
    assertEquals(true, found(new StateAskedThroughQueries(), reader, "package p; interface Mode { boolean isRaw();"
        + " boolean hasEcho(); } class Raw implements Mode { public boolean isRaw() { return true; } public boolean"
        + " hasEcho() { return false; } } class Cooked implements Mode { public boolean isRaw() { return false; }"
        + " public boolean hasEcho() { return true; } }").get(0).reading().orElseThrow().because()
        .contains("is already a family of the project (2 subtypes)"));
  }
}
