package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import com.github.javaparser.ast.expr.MethodCallExpr;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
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

  /** F4 review: a type's static fields are not its parts, and do not count against the coverage of a run. */
  @Test
  void staticFieldsOfTheTypeDoNotCountAgainstTheRun() {
    String write = "package p; interface Screen { void write(int column, int row, String text); }";
    assertEquals(List.of("src/main/java/p/F1.java|p.Screen.write(int, int, String)|p.TextPoint"),
        keys(new PrimitiveWhereTypeExists(), "package p; record TextPoint(int column, int row) { static final int"
            + " ORIGIN = 0; static final int LIMIT = 9; }", write));
    assertEquals(List.of("src/main/java/p/F1.java|p.Screen.write(int, int, String)|p.TextPoint"),
        keys(new PrimitiveWhereTypeExists(), "package p; final class TextPoint { static final TextPoint ZERO = null;"
            + " static int made; static int lost; int column; int row; }", write));
  }

  /** The longest run held by a type that it covers wins: the four of TextArea, not the two of TextPoint. */
  @Test
  void aLongRunThatCoversItsTypeHidesTheShorterOnes() {
    assertEquals(List.of("src/main/java/p/F1.java|p.Toolkit.area(int, int, int, int)|p.TextArea"),
        keys(new PrimitiveWhereTypeExists(), "package p; record TextArea(int column, int row, int columns, int rows)"
            + " {} record TextPoint(int column, int row) {}", "package p; interface Area {} interface Toolkit {"
            + " Area area(int column, int row, int columns, int rows); }"));
  }

  /** chuin's Painter keeps a screen and a position among 18 fields: the position is still a TextPoint. */
  @Test
  void aLongRunThatLeavesOutMuchOfItsTypeGivesWayToAShorterOne() {
    assertEquals(List.of("src/main/java/p/F2.java|p.Caption.highlight(Screen, int, int, Tint)|p.TextPoint"),
        keys(new PrimitiveWhereTypeExists(), "package p; interface Screen {} class Tint {} record TextPoint(int"
            + " column, int row) {}", "package p; class Painter { Screen screen; int column; int row; int a; int b;"
            + " int c; void paint() { } }", "package p; interface Caption { void highlight(Screen screen, int column,"
            + " int row, Tint tint); }"));
  }

  /** F2 in the form (b): the method that builds Rule is not told to take it; the other two places are. */
  @Test
  void anIdInTheMethodThatBuildsItsTypeIsNotNamed() {
    assertEquals(List.of("src/main/java/p/F1.java|p.Gate.a(String)|p.Rule|ruleId",
        "src/main/java/p/F1.java|p.Gate.b(String)|p.Rule|ruleId"), keys(new PrimitiveWhereTypeExists(),
        "package p; class Rule { }", "package p; class Gate { Rule make(String ruleId) { return new Rule(); }"
            + " void a(String ruleId) { } void b(String ruleId) { } }"));
  }

  /** What a method builds is compared with the scope it is written with: Book.Entry is not Ledger.Entry. */
  @Test
  void buildingAHomonymWrittenWithItsScopeLeavesTheOtherTypeTold() {
    assertEquals(List.of("src/main/java/p/F1.java|p.Template.text(String, String)|p.Ledger.Entry"),
        keys(new PrimitiveWhereTypeExists(), "package p; class Ledger { record Entry(String id, String ruleId) {} }"
            + " class Book { record Entry(int page, int line, int column) {} }", "package p; class Template {"
            + " Book.Entry text(String id, String ruleId) { return new Book.Entry(1, 2, 3); } }")
            .stream().filter(key -> !key.endsWith("|ruleId")).toList());
  }

  /** F5: a generic word with a number is still generic, a letter with a number is not (review: x1, y1 are corners). */
  @Test
  void aNumberedGenericNameIsGeneric() {
    assertEquals(List.of(true, true, false, false, false, false), List.of("value1", "text2", "x1", "address1",
        "port2", "row").stream().map(name -> new ConceptName(name).generic()).toList());
  }

  private static String numbered(String name) {
    return "package p; class Alu { void add(int " + name + ") { } void sub(int " + name + ") { } } class Bus {"
        + " void put(int " + name + ") { } } class Port { void out(int " + name + ") { } }";
  }

  @Test
  void aNumberedGenericNameIsNoConceptButANumberedConceptIs() {
    assertEquals(List.of(), found(new ConceptAsPrimitive(), numbered("value1")));
    assertEquals(4, found(new ConceptAsPrimitive(), numbered("address1")).size());
  }

  private static String carried(String group) {
    return "package p; class Register {} class Alu { void add(" + group + ") { } void sub(" + group + ") { } }"
        + " class Flags { void set(" + group + ") { } }";
  }

  /** oozx's true groups keep a part that is not generic; only an all-generic group is left out. */
  @Test
  void aGroupOfNumberedGenericNamesIsLeftOutUnlessAPartIsNot() {
    assertEquals(3, found(new ParametersTravelTogether(), carried("Register r, int value1, int value2")).size());
    assertEquals(3, found(new ParametersTravelTogether(), carried("int carry, int value1, int value2")).size());
    assertEquals(List.of(), found(new ParametersTravelTogether(), carried("int value1, int value2, int x")));
  }

  @Test
  void aRunOfNumberedGenericNamesIsNotThePartsOfAType() {
    assertEquals(List.of(), found(new PrimitiveWhereTypeExists(), "package p; record Pair(int value1, int value2) {}",
        "package p; interface Alu { void add(int value1, int value2); }"));
  }

  private static final String PARTS = "package p; class MemoryBus {} class Ula {} class Clock {} class State {}"
      + " class Display {} abstract class Instruction {} interface Wiring {}";

  /** F8: oozx's ContendedWiring, Cpu and SpeccyPhaseProcessor: collaborators injected into unrelated types. */
  @Test
  void collaboratorsWiredIntoConstructorsOfUnrelatedTypesAreNoConcept() {
    assertEquals(List.of(), found(new ParametersTravelTogether(), PARTS, "package p; class ContendedWiring"
        + " implements Wiring { ContendedWiring(MemoryBus bus, Ula ula, Display display, Clock clock) { } }"
        + " class Cpu { Cpu(State state, MemoryBus bus, Display display, Ula ula, Clock clock) { } }"
        + " class PhaseProcessor { PhaseProcessor(State state, MemoryBus bus, Ula ula, Clock clock) { } }"));
  }

  /** What stays: a family of constructors (oozx's Adc, Add...), a primitive among them, a method that carries them. */
  @Test
  void aFamilyOfConstructorsAPrimitivePartOrAMethodKeepTheGroup() {
    String family = "package p; class Adc extends Instruction { Adc(MemoryBus bus, Ula ula, Clock clock) { } }"
        + " class Add extends Instruction { Add(MemoryBus bus, Ula ula, Clock clock) { } } class Sub extends"
        + " Instruction { Sub(MemoryBus bus, Ula ula, Clock clock) { } }";
    assertEquals(3, found(new ParametersTravelTogether(), PARTS, family).size());
    assertEquals(3, found(new ParametersTravelTogether(), PARTS, "package p; class A { A(MemoryBus bus, Ula ula,"
        + " String where) { } } class B { B(MemoryBus bus, Ula ula, String where) { } } class C { C(MemoryBus bus,"
        + " Ula ula, String where) { } }").size());
    assertEquals(3, found(new ParametersTravelTogether(), PARTS, "package p; class A { A(MemoryBus bus, Ula ula,"
        + " Clock clock) { } } class B { B(MemoryBus bus, Ula ula, Clock clock) { } } class C { void run(MemoryBus"
        + " bus, Ula ula, Clock clock) { } }").size());
    assertEquals(3, found(new ParametersTravelTogether(), "package p; class A { void a(String iconFile, String"
        + " text, String tooltip) { } void b(String iconFile, String text, String tooltip) { } } class B {"
        + " void c(String iconFile, String text, String tooltip) { } }").size());
  }

  private static final String READER = "package p; class Reader { Mode mode; int a() { return mode.isRaw() ? 1 : 0; }"
      + " int b() { while (!mode.isRaw()) { return 2; } return 0; } int c() { if (mode.hasEcho() || mode.isRaw()) {"
      + " return 3; } return 0; } }";

  /** F9 (D11, part 5): the field asked is already of a family of the project; that family is named, not a new one. */
  @Test
  void aFieldOfAFamilyOfTheProjectNamesTheFamily() {
    List<Finding> found = found(new StateAskedThroughQueries(), READER, "package p; interface Mode {"
        + " boolean isRaw(); boolean hasEcho(); } class Raw implements Mode { public boolean isRaw() { return true; }"
        + " public boolean hasEcho() { return false; } } class Cooked implements Mode { public boolean isRaw() {"
        + " return false; } public boolean hasEcho() { return true; } }");
    assertEquals("`mode` is never changed by a method and is tested in 3 methods; `Mode { boolean isRaw(); boolean"
        + " hasEcho(); }` is already a family of the project (2 subtypes): its members can take what the tests"
        + " decide", found.get(0).reading().orElseThrow().because());
  }

  @Test
  void aFieldOfAnEnumOrOfOneImplementationReadsAsBefore() {
    String before = "`mode` is never changed by a method and is tested in 3 methods; `ReaderStrategy` (a suggested"
        + " name)";
    assertEquals(before, found(new StateAskedThroughQueries(), READER, "package p; enum Mode { RAW; boolean isRaw()"
        + " { return true; } boolean hasEcho() { return false; } }").get(0).reading().orElseThrow().because());
    assertEquals(before, found(new StateAskedThroughQueries(), READER, "package p; interface Mode {"
        + " boolean isRaw(); boolean hasEcho(); } class Raw implements Mode { public boolean isRaw() { return true; }"
        + " public boolean hasEcho() { return false; } }").get(0).reading().orElseThrow().because());
  }

  /** C1 of the calibration: what F3 changes in Fitting.holding reaches only candidates (Fitting aside). */
  @Test
  void onlyCandidatesAskWhichTypesHoldAGroup() {
    Path root = Path.of("").toAbsolutePath();
    List<String> asking = new Parser().parseAll(new SourceTree(root, List.of()).under(List.of(root.resolve(
        "src/main/java")))).stream().filter(file -> file.unit().stream().flatMap(unit -> unit.findAll(
            MethodCallExpr.class, call -> call.getNameAsString().equals("holding")).stream()).findAny().isPresent())
        .map(file -> Path.of(file.name()).getFileName().toString()).filter(name -> !name.equals("Fitting.java"))
        .sorted().toList();
    assertEquals(List.of("ParametersTravelTogether.java", "PrimitiveWhereTypeExists.java"), asking);
    Set<String> active = new RuleCatalog(Settings.DEFAULTS).ids();
    assertFalse(active.contains("parameters-travel-together") || active.contains("primitive-where-type-exists"));
  }

  @Test
  void anIdNamedAfterATypeStillCountsInAParameterAndAField() {
    assertEquals(List.of("src/main/java/p/F1.java|p.Gate.judge(String)|p.Rule|ruleId",
        "src/main/java/p/F1.java|p.Gate|p.Rule|ruleId"), keys(new PrimitiveWhereTypeExists(), "package p; class Rule { }",
        "package p; class Gate { void judge(String ruleId) { } String ruleId; }"));
  }
}
