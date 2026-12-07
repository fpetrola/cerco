package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.stmt.ReturnStmt;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** What the rules say of calls, methods, fields and accessors, each on the snippet that shows it. */
class AstVocabularyTest {
  private static final String SOURCE = "package p;\nclass Deck {\n  int top;\n"
      + "  @Override public boolean equals(Object o) { return o.getClass() == getClass(); }\n"
      + "  void setTop(int top) { this.top = top; other.setOn(true); this.go(); go(); super.go(); }\n"
      + "  int size(int at, String name, int more) {\n    return Integer.class.cast(top);\n  }\n"
      + "  class Card { void play() { java.util.function.Function<Object, Integer> f = Integer.class::cast; } }\n}\n";
  private final CompilationUnit unit = StaticJavaParser.parse(SOURCE);

  private MethodCallExpr call(String text) {
    return unit.findFirst(MethodCallExpr.class, one -> one.toString().equals(text)).orElseThrow();
  }

  private MethodDeclaration method(String name) {
    return unit.findFirst(MethodDeclaration.class, one -> one.getNameAsString().equals(name)).orElseThrow();
  }

  @Test
  void aCallSaysItsNameArityReceiverAndOverload() {
    Call call = new Call(call("other.setOn(true)"));
    assertEquals("setOn", call.name());
    assertEquals(1, call.arity());
    assertEquals(Optional.of("other"), call.receiver());
    assertEquals("setOn/1", call.overload().key());
    assertFalse(call.onItself());
    assertEquals(Optional.empty(), new Call(call("this.go()")).receiver());
    assertEquals(Optional.empty(), new Call(call("super.go()")).receiver());
    assertTrue(new Call(call("this.go()")).onItself());
    assertTrue(new Call(call("go()")).onItself());
    assertFalse(new Call(call("super.go()")).onItself());
  }

  @Test
  void aCallKnowsTheProtocolOfEveryObject() {
    assertTrue(new Call(call("o.getClass()")).asksItsClass());
    assertTrue(new Call(call("Integer.class.cast(top)")).casts());
    assertFalse(new Call(call("other.setOn(true)")).casts());
    assertTrue(new Call(StaticJavaParser.parseExpression("a.equals(b)").asMethodCallExpr()).compares());
    assertFalse(new Call(StaticJavaParser.parseExpression("a.equals(b, c)").asMethodCallExpr()).compares());
    assertTrue(new Spot(call("o.getClass()")).insideEquals());
    assertFalse(new Spot(call("go()")).insideEquals());
    assertTrue(ObjectProtocol.CAST.names(unit.findFirst(MethodReferenceExpr.class).orElseThrow().getIdentifier()));
  }

  @Test
  void aCallSetsByEachAccessor() {
    assertTrue(new Call(call("other.setOn(true)")).sets(Accessor.SETTER));
    assertFalse(new Call(call("go()")).sets(Accessor.SET_PREFIXED));
    assertTrue(new Call(StaticJavaParser.parseExpression("a.settle(b)").asMethodCallExpr())
        .sets(Accessor.SET_PREFIXED));
    assertFalse(new Call(StaticJavaParser.parseExpression("a.settle(b)").asMethodCallExpr()).sets(Accessor.SETTER));
  }

  @Test
  void theAccessorsAreNamedVariantsOfOneNotion() {
    assertTrue(Accessor.SETTER.names("setX$y"));
    assertFalse(Accessor.WORD_SETTER.names("setX$y"));
    assertEquals(Optional.of("Halted"), Accessor.WORD_SETTER.property("setHalted"));
    assertTrue(Accessor.SET_PREFIXED.names("set"));
    assertFalse(Accessor.SETTER.names("set"));
    assertEquals(Optional.of("Halted"), Accessor.GETTER.property("isHalted"));
    assertEquals(Optional.of("setHalted"), Accessor.GETTER.setterFor("isHalted"));
    assertEquals(Optional.empty(), Accessor.GETTER.setterFor("halted"));
    assertFalse(Accessor.GETTER.names("getX$y"));
    assertTrue(Accessor.LOOSE_GETTER.names("getX$y"));
  }

  @Test
  void aMethodSaysWhatTheBaselineCallsItAndWhereItIs() {
    Method size = new Method(method("size"));
    assertEquals("p.Deck.size(int, String, int)", size.member());
    assertEquals("size/3", size.overload().key());
    assertEquals(6, size.line());
    assertEquals(8, size.lastLine());
    assertEquals(Set.of("at", "more"), size.intParameters());
    assertTrue(size.answersInt());
    assertFalse(size.overrides());
    assertTrue(new Method(method("equals")).overrides());
    assertTrue(new Method(method("setTop")).sets(Accessor.SETTER));
    assertFalse(new Method(method("size")).sets(Accessor.SETTER));
    assertFalse(new Method(method("equals")).answersInt());
  }

  @Test
  void aSpotSaysItsLineMemberTypeAndParent() {
    Spot cast = new Spot(call("Integer.class.cast(top)"));
    assertEquals(7, cast.line());
    assertEquals("p.Deck.size(int, String, int)", cast.member());
    assertEquals("p.Deck", cast.type());
    ReturnStmt returned = unit.findFirst(ReturnStmt.class, one -> one.toString().contains("cast")).orElseThrow();
    assertEquals(Optional.of(returned), cast.parent(ReturnStmt.class));
    assertEquals(Optional.empty(), cast.parent(MethodDeclaration.class));
    ClassOrInterfaceDeclaration card = unit.findFirst(ClassOrInterfaceDeclaration.class,
        one -> one.getNameAsString().equals("Card")).orElseThrow();
    assertEquals("p.Deck", new Spot(card).member());
    assertEquals("p.Deck.Card", new DeclaredType(card).name());
    assertEquals("<file>", new Spot(unit.getPackageDeclaration().orElseThrow()).type());
    CallableDeclaration<?> play = method("play");
    assertEquals("p.Deck.Card.play()", new Method(play).member());
  }

  @Test
  void aFieldIsReachedBareOrThroughThis() {
    Expression qualified = StaticJavaParser.parseExpression("this.top");
    Expression bare = StaticJavaParser.parseExpression("top");
    Expression foreign = StaticJavaParser.parseExpression("other.top");
    assertEquals(Optional.of("top"), new FieldRef(qualified).anyName());
    assertEquals(Optional.of("top"), new FieldRef(bare).anyName());
    assertEquals(Optional.empty(), new FieldRef(foreign).anyName());
    assertEquals(Optional.of("top"), new FieldRef(qualified).nameNotShadowedBy(Set.of("top")));
    assertEquals(Optional.empty(), new FieldRef(bare).nameNotShadowedBy(Set.of("top")));
    assertEquals(Optional.of("top"), new FieldRef(bare).nameNotShadowedBy(Set.of()));
  }

  @Test
  void anOverloadIsANameAndHowManyItTakes() {
    assertEquals("equals/1", new Overload("equals", 1).key());
    assertEquals("a/0", new Overload("a", 0).key());
  }

  @Test
  void theGeneralNamesAreOneClosedList() {
    assertEquals(List.of(), Stream.of("value", "text", "name", "index", "id", "key", "count", "size", "length", "line",
        "message", "s", "i", "n", "x", "y", "offset", "start", "end").filter(name -> !new ConceptName(name).generic())
        .toList());
    assertEquals(List.of(), Stream.of("address", "rule", "column", "values", "texts", "names", "ruleId", "a", "z",
        "begin", "label", "width").filter(name -> new ConceptName(name).generic()).toList());
  }
}
