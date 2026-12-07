package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fpetrola.cerco.model.Ceilinged;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The six ceilings of the OOP grammar, each over its ceiling and right at it. */
class GrammarBudgetsTest {
  private final Snippets snippets = new Snippets();

  private List<String> details(Rule rule, String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(rule, files).stream().map(Finding::detail).toList();
  }

  private String repeated(int times, String each) {
    return IntStream.range(0, times).mapToObj(i -> each.replace("#", String.valueOf(i)))
        .collect(Collectors.joining(" "));
  }

  @Test
  void aMethodOverFifteenStatements() {
    assertEquals(List.of("17 statements in p.A.f() (ceiling 15)"), details(new MethodStatements(),
        "package p; class A { void f() { " + repeated(17, "g();") + " } void g() { " + repeated(15, "f();")
            + " } }"));
  }

  @Test
  void aMethodOverFourParameters() {
    assertEquals(List.of("5 parameters in p.A.f(int, int, int, int, int) (ceiling 4)"), details(new MethodParameters(),
        "package p; class A { A(int a, int b, int c, int d, int e) {} void f(int a, int b, int c, int d, int e) {}"
            + " void g(int a, int b, int c, int d) {} }"));
  }

  @Test
  void aMethodOverFiveDecisions() {
    assertEquals(List.of("6 decisions in p.A.f(int) (ceiling 5)"), details(new MethodDecisions(),
        "package p; class A { int f(int x) { " + repeated(6, "if (x > #) { x--; }") + " return x; }"
            + " int g(int x) { " + repeated(5, "if (x > #) { x--; }") + " return x; } }"));
  }

  @Test
  void aMethodNestedOverThreeLevels() {
    assertEquals(List.of("4 levels of nesting in p.A.f(int) (ceiling 3)"), details(new MethodNesting(),
        "package p; class A { void f(int x) { while (x > 0) { for (int i = 0; i < x; i++) { if (i > 1) {"
            + " if (x > 2) { x--; } } } } } void g(int x) { while (x > 0) { for (int i = 0; i < x; i++) {"
            + " if (i > 1) { x--; } } } } }"));
  }

  @Test
  void aTypeOverEightFields() {
    assertEquals(List.of("9 fields in p.A (ceiling 8)"), details(new TypeFields(),
        "package p; class A { " + repeated(9, "int a#;") + " static int s; } record R(" + "int a, int b, int c, int d,"
            + " int e, int f, int g, int h) { }"));
  }

  @Test
  void aTypeWithFieldsOverSixtyMethods() {
    String methods = repeated(61, "void m#() {}");
    assertEquals(List.of("61 methods in p.A (ceiling 60)"), details(new TypeMethods(),
        "package p; class A { int state; " + methods + " }",
        "package p; class Facade { " + methods + " }",
        "package p; class At { int state; " + repeated(60, "void m#() {}") + " }"));
  }

  @Test
  void theRootOfThreeSubtypesIsNotHeldToTheMethodCeiling() {
    assertEquals(List.of(), details(new TypeMethods(),
        "package p; class Root { int state; " + repeated(61, "void m#() {}") + " }",
        "package p; class A extends Root { } class B extends Root { } class C extends Root { }"));
  }

  @Test
  void theMethodCeilingIsAProjectRuleThatKeepsCeilings() {
    assertFalse(new TypeMethods().perFile());
    assertEquals(new Ceilinged(60), new TypeMethods().bookkeeping());
  }
}
