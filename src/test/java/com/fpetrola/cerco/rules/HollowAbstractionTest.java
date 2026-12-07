package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** hollow-abstraction (F11), and the table of cheap ways out of the rules that ask for a model: which rule sees each. */
class HollowAbstractionTest {
  private final Snippets snippets = new Snippets();

  private List<Finding> found(Rule rule, String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(rule, files);
  }

  @Test
  void anInterfaceThatOffersNothingToTwoImplementationsIsHollow() {
    List<Finding> found = found(new HollowAbstraction(), "package p; interface Marked {}"
        + " class A implements Marked {} class B implements Marked {}");
    assertEquals(1, found.size(), found.toString());
    assertEquals("src/main/java/p/F0.java|p.Marked", found.get(0).key().text());
    assertEquals("`Marked` offers nothing and 2 types implement it: A, B", found.get(0).detail());
  }

  /** Way out row 4: a State interface of two implementations that only answers isX(): hollow-abstraction (b). */
  @Test
  void aStateOfTwoImplementationsThatOnlyAnswersIsXIsHollow() {
    List<Finding> found = found(new HollowAbstraction(), "package p; interface OrderState { boolean isPaid();"
        + " boolean isOpen(); static OrderState none() { return null; } }"
        + " class Paid implements OrderState { public boolean isPaid() { return true; } public boolean isOpen() {"
        + " return false; } } class Open implements OrderState { public boolean isPaid() { return false; }"
        + " public boolean isOpen() { return true; } }");
    assertEquals("`OrderState` offers only accessors (isPaid(), isOpen()) and 2 types implement it: Open, Paid",
        found.get(0).detail());
    assertEquals("whoever reads isPaid(), isOpen() decides what each implementation of `OrderState` should do",
        found.get(0).reading().orElseThrow().because());
  }

  /** U1: one implementation, sealed to one, an operation that does something, or an abstract class: never. */
  @Test
  void oneImplementationSealedToOneAnOperationOrAnAbstractClassAreNoFinding() {
    assertEquals(List.of(), found(new HollowAbstraction(), "package p; interface Marked {} class A implements"
        + " Marked {}"));
    assertEquals(List.of(), found(new HollowAbstraction(), "package p; sealed interface Marked permits A {}"
        + " final class A implements Marked {} class B extends A {}"));
    assertEquals(List.of(), found(new HollowAbstraction(), "package p; interface Shape { boolean isRound();"
        + " int area(); } class A implements Shape { public boolean isRound() { return true; } public int area() {"
        + " return 1; } } class B implements Shape { public boolean isRound() { return false; } public int area() {"
        + " return 2; } }"));
    assertEquals(List.of(), found(new HollowAbstraction(), "package p; abstract class Base { int x() { return 1; } }"
        + " class A extends Base {} class B extends Base {}"));
  }

  /** Way out row 1: a record wrapping a primitive, read outside. Not data-without-behaviour's: an open way out. */
  @Test
  void aRecordWrappingAPrimitiveReadOutsideIsAnOpenWayOut() {
    String source = "package p; record Amount(long cents) {} class Till { long a(Amount x) { return x.cents() + 1; }"
        + " long b(Amount x) { return x.cents() * 2; } boolean c(Amount x) { return x.cents() > 9; } }";
    assertEquals(List.of(), found(new DataWithoutBehaviour(), source));
    assertEquals(1, found(new MethodIgnoresItsObject(), source).size());
  }

  /** Way out row 2: a mute parameter object taken apart in each method: data-without-behaviour. */
  @Test
  void aMuteParameterObjectTakenApartInEachMethodIsDataWithoutBehaviour() {
    assertEquals(2, found(new DataWithoutBehaviour(), "package p; record At(int row, int column, String why) {}"
        + " class Board { void put(At at) { System.out.println(at.row() + at.column() + at.why()); } }"
        + " class Paint { void dot(At at) { System.out.println(at.column() * at.row() + at.why()); } }").size());
  }

  /** Way out row 3: a mutable bean with setters: state-without-behaviour, as it stands. */
  @Test
  void aMutableBeanWithSettersIsStateWithoutBehaviour() {
    assertEquals(1, found(new StateWithoutBehaviour(), "package p; class Order { private String id;"
        + " private int total; public String getId() { return id; } public void setId(String id) { this.id = id; }"
        + " public int getTotal() { return total; } public void setTotal(int total) { this.total = total; } }")
        .size());
  }

  /** Way out row 5: a visitor with empty defaults: total-visitor. */
  @Test
  void aVisitorWithEmptyDefaultsIsTotalVisitors() {
    assertEquals(1, found(new TotalVisitor(), ModelCandidatesTest.VISITED, "package p; interface Look {"
        + " void visit(Round r); default void visit(Square s) {} default void visit(Star s) {} }").size());
  }

  /** Way out row 6: a method of adornment nobody calls: unused-member. */
  @Test
  void aMethodOfAdornmentNobodyCallsIsUnused() {
    List<Finding> found = found(new UnusedMember(), "package p; class Order { private int total; int total() {"
        + " return total; } String describe() { return \"order \" + total; } } class Use { int u(Order o) {"
        + " return o.total(); } }");
    assertEquals(1, found.stream().filter(finding -> finding.detail().contains("Order.describe()")).count());
  }
}
