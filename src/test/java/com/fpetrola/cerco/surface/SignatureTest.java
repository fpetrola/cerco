package com.fpetrola.cerco.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A signature of the surface read as a value: its type, its member, its type parameters and how a test names it. */
class SignatureTest {

  @Test
  void aTypeSaysItsTypeAndKind() {
    Signature type = Signature.ofType("p.Outer.Inner", "interface");
    assertEquals("p.Outer.Inner interface", type.text());
    assertTrue(type.isType());
    assertEquals("p.Outer.Inner", type.type());
    assertEquals("interface", type.kind());
    assertEquals("Inner", type.name());
  }

  @Test
  void aGenericMethodKeepsItsTypeParametersBeforeTheType() {
    Signature held = Signature.ofMember("p.Box",
        "<T extends java.util.List<String>> held(java.util.function.Supplier<T>): T");
    assertEquals("<T extends java.util.List<String>> p.Box#held(java.util.function.Supplier<T>): T", held.text());
    assertFalse(held.isType());
    assertEquals("p.Box", held.type());
    assertEquals("<T extends java.util.List<String>> held(java.util.function.Supplier<T>): T", held.member());
    assertEquals("held", held.name());
  }

  @Test
  void aMemberIsNamedByWhatPrecedesItsParametersOrType() {
    assertEquals("MAX", new Signature("q.Only#MAX: int").name());
    assertEquals("ON", new Signature("p.Mode#ON").name());
    assertEquals("Box", new Signature("p.Box#<init>(int)").name());
    assertEquals("show", new Signature("p.Shown#show(String): void").name());
  }

  @Test
  void aTestNamesATypeAConstructorOrAMember() {
    assertTrue(new Signature("p.Box class").namedIn("Box box;"));
    assertFalse(new Signature("p.Box class").namedIn("Boxes"));
    assertTrue(new Signature("p.Box#<init>(int)").namedIn("new  Box(3)"));
    assertTrue(new Signature("p.Box#<init>(int)").namedIn("Stream.map(Box::new)"));
    assertFalse(new Signature("p.Box#<init>(int)").namedIn("Box box;"));
    assertTrue(new Signature("<T> p.Box#held(java.util.function.Supplier<T>): T").namedIn("box.held(s)"));
    assertTrue(new Signature("<K, V> p.Box#<init>(K, V)").namedIn("new Box<>(k, v)"));
    assertFalse(new Signature("<K, V> p.Box#<init>(K, V)").namedIn("new Other()"));
  }

  @Test
  void signaturesSortAsTheirText() {
    assertTrue(new Signature("a.A class").compareTo(new Signature("a.A#x(): int")) < 0);
    assertEquals("p.Box class", new Signature("p.Box class").toString());
  }
}
