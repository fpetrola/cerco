package com.fpetrola.cerco.measure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.CallableDeclaration;
import org.junit.jupiter.api.Test;

class MethodShapeTest {
  private final JavaParser parser = new JavaParser(new ParserConfiguration()
      .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21));

  /** The first method or constructor of a class around the members given. */
  private MethodShape of(String members) {
    CallableDeclaration<?> callable = parser.parse("class A { int field; " + members + " }").getResult().orElseThrow()
        .findFirst(CallableDeclaration.class).orElseThrow();
    return new MethodShape(callable);
  }

  @Test
  void aStreamChainOverEightLinesIsOneStatement() {
    assertEquals(1, of("""
        java.util.List<String> f(java.util.List<String> xs) {
          return xs.stream()
              .filter(x -> !x.isEmpty())
              .map(String::trim)
              .map(x -> x + "!")
              .sorted()
              .distinct()
              .limit(3)
              .toList();
        }""").statements());
  }

  @Test
  void aLambdaWithABlockAddsItsStatements() {
    assertEquals(4, of("void f(java.util.List<String> xs) { xs.forEach(x -> { int a = 1; int b = 2; g(a + b); }); }"
        + " void g(int x) {}").statements());
  }

  @Test
  void blocksAreNotStatementsButWhatTheyHoldIs() {
    assertEquals(3, of("void f(int x) { { x++; } if (x > 0) { x--; } }").statements());
  }

  @Test
  void whatAnAnonymousOrLocalClassDeclaresIsMeasuredApart() {
    MethodShape shape = of("Runnable f(int x) { Runnable r = new Runnable() { public void run() { if (x > 0) {"
        + " System.out.println(x); } } }; return r; }");
    assertEquals(2, shape.statements());
    assertEquals(0, shape.decisions());
    assertEquals(0, shape.nesting());
  }

  @Test
  void parametersAreTheCallablesOwn() {
    assertEquals(3, of("void f(int a, int b, int c) { java.util.function.BiFunction<Integer, Integer, Integer> s ="
        + " (x, y) -> x + y; }").parameters());
  }

  @Test
  void eachBranchAndLoopIsADecision() {
    assertEquals(6, of("int f(int x) { if (x > 0) { x--; } for (int i = 0; i < x; i++) {} for (int y : new int[0]) {}"
        + " while (x > 9) { x--; } do { x++; } while (x < 0); return x > 1 ? 1 : 0; }").decisions());
  }

  @Test
  void eachAndAndOrIsADecision() {
    assertEquals(2, of("boolean f(boolean a, boolean b, boolean c) { return a && b || c; }").decisions());
  }

  @Test
  void eachCaseButTheDefaultIsADecision() {
    assertEquals(3, of("int f(int x) { switch (x) { case 1: return 1; case 2: return 2; case 3: return 3;"
        + " default: return 0; } }").decisions());
  }

  @Test
  void catchingIsNotADecision() {
    assertEquals(0, of("void f() { try { g(); } catch (RuntimeException e) { g(); } } void g() {}").decisions());
  }

  @Test
  void anElseIfDoesNotGoDeeper() {
    assertEquals(1, of("int f(int x) { if (x > 0) { return 1; } else if (x < 0) { return -1; } else if (x == 9) {"
        + " return 9; } else { return 0; } }").nesting());
  }

  @Test
  void anIfInAForInABlockLambdaIsThreeDeep() {
    assertEquals(3, of("void f(java.util.List<int[]> xs) { xs.forEach(x -> { for (int y : x) { if (y > 0) {"
        + " g(y); } } }); } void g(int y) {}").nesting());
  }

  @Test
  void aTryIsNotDeeper() {
    assertEquals(1, of("void f(int x) { try { if (x > 0) { g(); } } finally { g(); } } void g() {}").nesting());
  }

  @Test
  void flatCodeHasNoNesting() {
    assertEquals(0, of("int f(int x) { int y = x + 1; return y; }").nesting());
  }

  @Test
  void namingThisUsesTheObject() {
    assertTrue(of("Object f() { return this; }").usesItsObject());
  }

  @Test
  void callingWithoutReceiverUsesTheObject() {
    assertTrue(of("void f(int x) { g(x); } void g(int x) {}").usesItsObject());
  }

  @Test
  void aNameThatIsNeitherLocalNorParameterUsesTheObject() {
    assertTrue(of("int f(int x) { return x + field; }").usesItsObject());
  }

  @Test
  void onlyParametersLocalsAndCallsWithReceiverDoNotUseTheObject() {
    assertFalse(of("int f(String s, java.util.List<String> xs) { int n = s.length(); for (String x : xs) {"
        + " n += x.length(); } xs.forEach(y -> y.trim()); try { n++; } catch (RuntimeException e) { e.getMessage(); }"
        + " return n; }").usesItsObject());
  }

  @Test
  void aSingleCallOnAFieldForwardsToTheField() {
    assertEquals(MethodShape.Forward.FIELD, of("int f(int x) { return field.hashCode(); }").forwards());
    assertEquals(MethodShape.Forward.FIELD, of("void f() { this.field.hashCode(); }").forwards());
  }

  @Test
  void aSingleCallOnItselfForwardsToItself() {
    assertEquals(MethodShape.Forward.SELF, of("int f(int x) { return g(x, 1); } int g(int x, int y) { return y; }")
        .forwards());
    assertEquals(MethodShape.Forward.SELF, of("void f() { this.g(); } void g() {}").forwards());
  }

  @Test
  void moreThanOneStatementOrACallOnAParameterDoesNotForward() {
    assertEquals(MethodShape.Forward.NONE, of("int f(String s) { return s.length(); }").forwards());
    assertEquals(MethodShape.Forward.NONE, of("int f() { g(); return g(); } int g() { return 1; }").forwards());
  }
}
