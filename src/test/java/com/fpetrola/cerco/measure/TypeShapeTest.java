package com.fpetrola.cerco.measure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.TypeDeclaration;
import org.junit.jupiter.api.Test;

class TypeShapeTest {
  private final JavaParser parser = new JavaParser(new ParserConfiguration()
      .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21));

  private TypeShape of(String source) {
    return new TypeShape(parser.parse(source).getResult().orElseThrow().findFirst(TypeDeclaration.class)
        .orElseThrow());
  }

  @Test
  void methodsAreTheTypesOwnWithoutConstructorsOrNestedMembers() {
    TypeShape shape = of("class A { A() {} void f() {} int g() { return 1; } class B { void h() {} } }");
    assertEquals(2, shape.methods());
    assertEquals(2, shape.shapes().size());
  }

  @Test
  void fieldsAreInstanceFieldsAndNotStaticOnes() {
    assertEquals(3, of("class A { int a, b; String c; static int d; static final int E = 1; }").fields());
  }

  @Test
  void aRecordsComponentsAreFields() {
    assertEquals(2, of("record R(int a, int b) { static int count; int sum() { return a + b; } }")
        .fields());
  }

  @Test
  void onlyDataWhenItsMethodsOnlyGetSetOrAreTheObjectProtocol() {
    assertEquals(true, of("class A { int a; int getA() { return a; } void setA(int a) { this.a = a; }"
        + " int a() { return this.a; } public String toString() { return \"a\" + a; } public int hashCode() { return a; }"
        + " public boolean equals(Object o) { return false; } }").onlyData());
    assertEquals(false, of("class A { int a; int b; int getSum() { return a + b; } }").onlyData());
    assertEquals(false, of("class A { int a; int size(String s) { return s.length(); } }").onlyData());
    assertEquals(false, of("class A { static int a; }").onlyData());
  }
}
