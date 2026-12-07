package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The candidates of the first step of the OOP grammar, each on the shape it is meant to catch. */
class GrammarCandidatesTest {
  private final Snippets snippets = new Snippets();

  private List<String> details(Rule rule, String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(rule, files).stream().map(Finding::detail).toList();
  }

  @Test
  void aRootThatRefusesWhatItsSubtypesInherit() {
    List<String> found = details(new RefusedInTheRoot(),
        "package p; class Shape { double area() { throw new UnsupportedOperationException(); } }",
        "package p; class Circle extends Shape { double area() { return 3; } } class Dot extends Shape { }");
    assertEquals(List.of("p.Shape.area() refuses what `Shape` hands down to Circle, Dot"), found);
  }

  @Test
  void aDefaultThatThrowsInAnInterfaceWithImplementors() {
    List<String> found = details(new RefusedInTheRoot(),
        "package p; interface Store { default void save() { throw new UnsupportedOperationException(); } }",
        "package p; class Disk implements Store { }");
    assertEquals(List.of("p.Store.save() refuses what `Store` hands down to Disk"), found);
  }

  @Test
  void aRefusalWithNoSubtypesOrThatOverridesIsNotARootsRefusal() {
    List<String> found = details(new RefusedInTheRoot(),
        "package p; class Alone { void go() { throw new IllegalStateException(); } }",
        "package p; class Base { void go() { } } class Middle extends Base { void go() { throw new Error(); } }"
            + " class Leaf extends Middle { }",
        "package p; class Tool { static void make() { throw new Error(); } private void hide() { throw new Error(); }"
            + " } class Hammer extends Tool { }");
    assertEquals(List.of(), found);
  }

  @Test
  void aMethodOfAnAnonymousClassIsNotTheEnclosingTypes() {
    String source = "package p; import java.util.*; class Bag { Iterator<String> each() { return new Iterator<>() {"
        + " public boolean hasNext() { return false; } public String next() { return \"\"; }"
        + " public void remove() { throw new UnsupportedOperationException(); } }; } void remove() { size(); }"
        + " int size() { return 1; } }";
    String below = "package p; class Sack extends Bag { } class Box extends Bag { }";
    assertEquals(List.of(), details(new RefusedInTheRoot(), source, below));
    assertEquals(List.of(), details(new OverriddenToNothing(),
        source.replace("class Bag", "class Bag extends Base"), "package p; class Base { void remove() { size(); }"
            + " int size() { return 1; } }"));
  }

  /** The body of an enum constant is a subtype of its enum that the index does not hold: left out, not the enum's. */
  @Test
  void aMethodOfAnEnumConstantsBodyIsLeftOut() {
    String source = "package p; enum Op implements Doer { PLUS { public void undo() { throw new Error(); }"
        + " public void act() { } }; public void act() { go(); } void go() { } }";
    String above = "package p; interface Doer { void act(); default void undo() { act(); } }";
    String below = "package p; class Inner { }";
    assertEquals(List.of(), details(new OverriddenToNothing(), source, above, below));
    assertEquals(List.of(), details(new RefusedInTheRoot(), source, above, below));
  }

  private List<String> keys(Rule rule, String source) {
    return new WholeProjectTrial().of(rule, List.of(snippets.parse("src/main/java/p/F0.java", source))).stream()
        .map(found -> found.key().text()).toList();
  }

  @Test
  void anOptionalAskedAndThenTaken() {
    List<String> found = details(new OptionalAsked(),
        "package p; import java.util.*; class A { Optional<String> name;"
            + " String f(Optional<String> o) { if (o.isPresent()) { return o.get(); } return \"\"; }"
            + " String g(Optional<String> o) { if (o.isEmpty()) { return \"\"; } return o.orElseThrow(); }"
            + " String h(List<String> list) { if (list.isEmpty()) { return \"\"; } return list.get(0); }"
            + " String i(Optional<String> o) { return o.map(String::trim).orElseGet(() -> \"\"); }"
            + " boolean j() { return name.isPresent(); } }");
    assertEquals(List.of("`o` is asked whether it is there and then taken, in p.A.f(Optional)",
        "`o` is asked whether it is there and then taken, in p.A.g(Optional)"), found);
    assertEquals("src/main/java/p/F0.java|p.A.f(Optional)|o", keys(new OptionalAsked(),
        "package p; import java.util.*; class A { String f(Optional<String> o) { if (o.isPresent()) {"
            + " return o.get(); } return null; } }").get(0));
  }

  @Test
  void isEmptyCountsOnlyOnANameTheMethodSeesAsOptional() {
    List<String> found = details(new OptionalAsked(),
        "package p; import java.util.*; class A { Optional<String> kept;"
            + " String f(List<String> o) { if (o.isEmpty()) { return \"\"; } return o.get(0); }"
            + " String g(Optional<String> o) { return o.orElse(\"\"); }"
            + " String h(Supplier o) { if (o.isEmpty()) { return \"\"; } return o.get(); }"
            + " String k() { if (kept.isEmpty()) { return \"\"; } return kept.get(); } }"
            + " interface Supplier { boolean isEmpty(); String get(); }");
    assertEquals(List.of("`kept` is asked whether it is there and then taken, in p.A.k()"), found);
  }

  @Test
  void anOptionalTurnedBackIntoNull() {
    List<String> found = details(new OptionalToNull(),
        "package p; import java.util.*; class A { String f(Optional<String> o) { return o.orElse(null); }"
            + " String g(Optional<String> o) { return o.orElse(\"\"); } }");
    assertEquals(List.of("`o.orElse(null)` turns the absence back into null, in p.A.f(Optional)"), found);
    assertEquals(List.of("src/main/java/p/F0.java|p.A.f(Optional)|orElse(null)"), keys(new OptionalToNull(),
        "package p; import java.util.*; class A { String f(Optional<String> o) { return o.orElse(null); } }"));
  }

  @Test
  void aSentinelReturnedAlongsideTheAnswer() {
    List<String> found = details(new SentinelReturned(),
        "package p; import java.util.*; class A { int find(int[] xs, int x) { for (int i = 0; i < xs.length; i++) {"
            + " if (xs[i] == x) { return i; } } return -1; }"
            + " String label(int x) { if (x > 0) { return \"+\" + x; } return \"\"; }"
            + " int none() { return -1; } int zero(int x) { if (x > 0) { return x; } return 0; }"
            + " String kept(Optional<String> o) { return o.orElse(\"\"); }"
            + " long far(long x) { return x > 9 ? x : -1L; } }");
    assertEquals(List.of("p.A.find(int[], int) answers -1 when it has no answer, and an answer otherwise",
        "p.A.label(int) answers \"\" when it has no answer, and an answer otherwise"), found);
    assertEquals(List.of("src/main/java/p/F0.java|p.A.f(int)|-1"), keys(new SentinelReturned(),
        "package p; class A { int f(int x) { if (x > 0) { return x; } return -1; } }"));
  }

  private String methods(int count, String body) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < count; i++) {
      out.append(" int m").append(i).append("() { ").append(body).append(" }");
    }
    return out.toString();
  }

  @Test
  void aTypeWhoseMethodsIgnoreTheirObject() {
    List<String> found = details(new MethodIgnoresItsObject(),
        "package p; class A { int n;" + methods(4, "n++; return n;")
            + " int twice(int x) { int y = x * 2; return y; } }",
        "package p; class B { int n;" + methods(11, "n++; return n;") + " int twice(int x) { return x * 2; } }",
        "package p; class C { int n;" + methods(4, "n++; return n;") + " @Override public String toString() {"
            + " return String.valueOf(1 + 2); } static int s(int x) { return x; } int e() { return 1; }"
            + " void v() { } void t() { throw new Error(); } }",
        "package p; interface I { default int twice(int x) { return x * 2; } }");
    assertEquals(List.of("1 of the 5 methods of p.A use nothing of its object (20%): twice(int)"), found);
  }

  @Test
  void aTypeOfStateWithoutBehaviour() {
    List<String> found = details(new StateWithoutBehaviour(),
        "package p; class Bean { int a; String b; int getA() { return a; } void setA(int a) { this.a = a; }"
            + " String getB() { return b; } public boolean equals(Object o) { return o == this; } }",
        "package p; class Empty { int a; }",
        "package p; class Sums { int a; int b; int getA() { return a; } int getSum() { return a + b; } }",
        "package p; class Works { int a; int getA() { return a; } void bump() { a++; } }",
        "package p; record Point(int x, int y) { }",
        "package p; class Value { final int a; Value(int a) { this.a = a; } int getA() { return a; } }",
        "package p; class Failed extends RuntimeException { int code; int getCode() { return code; } }",
        "package p; interface Named { String NAME = \"n\"; }");
    assertEquals(List.of("p.Bean keeps 2 fields and does nothing with them: its methods only get, set or compare",
        "p.Empty keeps 1 fields and does nothing with them: its methods only get, set or compare"), found);
  }
}
