package com.fpetrola.cerco.project;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.body.MethodDeclaration;
import java.util.List;
import org.junit.jupiter.api.Test;

class BodyTest {

  private Body of(String member) {
    return Body.of(StaticJavaParser.parse("abstract class A { " + member + " }")
        .findFirst(MethodDeclaration.class).orElseThrow());
  }

  @Test
  void anAbstractMethodHasNoBody() {
    assertEquals(Body.ABSENT, of("abstract void f();"));
  }

  @Test
  void anInterfaceMethodWithoutBodyHasNoBody() {
    assertEquals(Body.ABSENT, Body.of(StaticJavaParser.parse("interface I { void f(); }")
        .findFirst(MethodDeclaration.class).orElseThrow()));
  }

  @Test
  void anEmptyBodyIsEmpty() {
    assertEquals(Body.EMPTY, of("void f() {}"));
  }

  @Test
  void aBodyThatOnlyThrowsThrows() {
    assertEquals(Body.THROWS, of("void f() { throw new IllegalStateException(); }"));
  }

  @Test
  void returningALiteralIsAConstant() {
    assertEquals(List.of(Body.CONSTANT, Body.CONSTANT, Body.CONSTANT, Body.CONSTANT, Body.CONSTANT),
        List.of(of("int f() { return 1; }"), of("int f() { return -1; }"), of("String f() { return \"x\"; }"),
            of("boolean f() { return true; }"), of("char f() { return 'c'; }")));
  }

  @Test
  void anythingElseIsOther() {
    assertEquals(List.of(Body.OTHER, Body.OTHER, Body.OTHER, Body.OTHER, Body.OTHER),
        List.of(of("int f() { return X; }"), of("Object f() { return null; }"), of("int f() { return -x; }"),
            of("void f() { g(); }"), of("int f() { g(); return 1; }")));
  }
}
