package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The second calibration of the concept candidates, each adjustment on the sites of the F12 sample reduced to their
 * shape: the ones that have to go and the ones that may not be lost (plan of the calibration, F1-F9).
 */
class CalibratedCandidatesTest {
  private final Snippets snippets = new Snippets();

  private List<Finding> found(Rule rule, String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(rule, files);
  }

  private List<String> keys(Rule rule, String... sources) {
    return found(rule, sources).stream().map(finding -> finding.key().text()).toList();
  }

  /** Two sibling types that share their collaborators, as in the F12 sample: neither is the other's parts. */
  private void siblings(String fields) {
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), "package p; class Settle {} class PendingStory {}"
        + " class Ink {} class Life {} class Patch {} class Nodes {} class ReferenceIndex {} class Catalog {}",
        "package p; class One { " + fields + " void run() { } } class Two { " + fields + " void walk() { } }"), fields);
  }

  @Test
  void siblingTypesSharingTheirFieldsAreNotEachOthersParts() {
    siblings("Settle pending; int column; int row;");
    siblings("String where; PendingStory story;");
    siblings("Ink ink; Ink plain;");
    siblings("Life owned; Patch forget; Nodes nodes;");
    siblings("ReferenceIndex references; Catalog catalog;");
  }

  /** Known loss of F1, declared before writing it: chuin's MoveWindow keeps `columns, rows`, the parts of TextSize. */
  @Test
  void moveWindowsFieldsAreNoLongerTheLostTruePartsOfTextSize() {
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), "package p; record TextSize(int columns, int rows) {}",
        "package p; class MoveWindow { private final int columns; private final int rows;"
            + " MoveWindow(int columns, int rows) { this.columns = columns; this.rows = rows; } void run() { } }"));
  }

  @Test
  void theParametersOfTheSampleStillNameTheirType() {
    String geometry = "package p; record TextArea(int column, int row, int columns, int rows) {}"
        + " record TextPoint(int column, int row) {} interface Point {} interface Area {}";
    assertEquals(List.of("src/main/java/p/F1.java|p.Toolkit.area(int, int, int, int)|p.TextArea",
        "src/main/java/p/F1.java|p.Toolkit.point(int, int)|p.TextPoint"), keys(new PrimitiveWhereTypeExists(),
        geometry, "package p; interface Toolkit { Area area(int column, int row, int columns, int rows);"
            + " Point point(int column, int row); }"));
    assertEquals(List.of("src/main/java/p/F1.java|p.Screen.write(int, int, String)|p.TextPoint"),
        keys(new PrimitiveWhereTypeExists(), geometry, "package p; interface Screen {"
            + " void write(int column, int row, String text); }"));
    assertEquals(List.of("src/main/java/p/F1.java|p.Text.add(String, Ink)|p.Word"), keys(new PrimitiveWhereTypeExists(),
        "package p; class Ink {} final class Word { private final String text; private final Ink ink;"
            + " private final Ink plain; Word(String text, Ink ink, Ink plain) { this.text = text; this.ink = ink;"
            + " this.plain = plain; } }", "package p; import java.util.List; class Text { List<String> texts;"
            + " List<Ink> inks; Text add(String text, Ink ink) { texts.add(text); inks.add(ink); return this; } }"));
  }

  static final String LEDGER = "package p; class Narrowing {} final class CountedLedger { private final BaselineStore"
      + " store; private final String rule; private final Narrowing narrowing; CountedLedger(BaselineStore store,"
      + " String rule, Narrowing narrowing) { this.store = store; this.rule = rule; this.narrowing = narrowing; } }";

  /** F2: where the parts become the whole, as cerco's BaselineStore.counted, the method does not receive the whole. */
  @Test
  void aMethodOfAnotherTypeThatBuildsTheTypeIsNotToldToReceiveIt() {
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), LEDGER, "package p; import java.util.Map;"
        + " class BaselineStore { Map<String, CountedLedger> ledgers; CountedLedger counted(String rule, Narrowing"
        + " narrowing) { return ledgers.get(rule); } }"), "it answers the type");
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), LEDGER, "package p; import java.util.List;"
        + " class BaselineStore { List<Object> ledgers; void count(String rule, Narrowing narrowing) {"
        + " ledgers.add(new CountedLedger(this, rule, narrowing)); } }"), "it makes one with new");
  }

  /** A method that builds one holder of its parts is not told to receive another: TextToolkit.point and TextArea. */
  @Test
  void aMethodThatBuildsAnotherTypeStillNamesTheTypeThatHoldsThePartsButOneThatBuildsAHolderNamesNone() {
    String point = "package p; record TextPoint(int column, int row) {} record Cell(int column, int row, String text)"
        + " {} class Line {}";
    assertEquals(List.of("src/main/java/p/F1.java|p.Paint.dot(int, int)|p.TextPoint"),
        keys(new PrimitiveWhereTypeExists(), point, "package p; class Paint { Line dot(int column, int row) {"
            + " return new Line(); } }"));
    assertEquals(List.of(), keys(new PrimitiveWhereTypeExists(), point, "package p; class Paint {"
        + " TextPoint at(int column, int row) { return new TextPoint(column, row); } }"));
  }

  /** F3: chuin's Toolkit.screen(int columns, int rows) named MoveWindow by the alphabet; the value comes first. */
  @Test
  void theRecordThatHoldsThePartsIsNamedBeforeATypeThatWorksWithThem() {
    assertEquals(List.of("src/main/java/p/F2.java|p.Toolkit.screen(int, int)|p.TextSize"),
        keys(new PrimitiveWhereTypeExists(), "package p; record TextSize(int columns, int rows) {}",
            "package p; class MoveWindow { private final int columns; private final int rows; MoveWindow(int columns,"
                + " int rows) { this.columns = columns; this.rows = rows; } void visitWindow(Object window) { } }",
            "package p; interface Screen {} interface Toolkit { Screen screen(int columns, int rows); }"));
  }

  /** F4 (variant v2): two parts of a type of four are not its parts; two of three still are. */
  @Test
  void aRunThatLeavesOutMoreThanOneFieldOfTheTypeIsNotItsParts() {
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), "package p; final class Reference { int address;"
        + " int value; int offset; int register; }", "package p; interface Memory { void write(int address,"
        + " int value); }"));
    assertEquals(List.of("src/main/java/p/F1.java|p.Memory.write(int, int)|p.Reference"),
        keys(new PrimitiveWhereTypeExists(), "package p; final class Reference { int address; int value;"
            + " int offset; }", "package p; interface Memory { void write(int address, int value); }"));
  }

  /** C1 of the calibration: what F3 changes in Fitting.holding reaches only candidates. */
  @Test
  void onlyCandidatesAskWhichTypesHoldAGroup() throws IOException {
    Path main = Path.of("src/main/java");
    List<String> asking;
    try (Stream<Path> files = Files.walk(main)) {
      asking = files.filter(file -> file.toString().endsWith(".java")).filter(file -> read(file).contains(".holding("))
          .map(file -> file.getFileName().toString()).sorted().toList();
    }
    assertEquals(List.of("ParametersTravelTogether.java", "PrimitiveWhereTypeExists.java"), asking);
    Set<String> active = new RuleCatalog(Settings.DEFAULTS).ids();
    assertFalse(active.contains("parameters-travel-together") || active.contains("primitive-where-type-exists"));
  }

  private static String read(Path file) {
    try {
      return Files.readString(file);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Test
  void anIdNamedAfterATypeStillCountsInAParameterAndAField() {
    assertEquals(List.of("src/main/java/p/F1.java|p.Gate.judge(String)|p.Rule|ruleId",
        "src/main/java/p/F1.java|p.Gate|p.Rule|ruleId"), keys(new PrimitiveWhereTypeExists(), "package p; class Rule { }",
        "package p; class Gate { void judge(String ruleId) { } String ruleId; }"));
  }
}
