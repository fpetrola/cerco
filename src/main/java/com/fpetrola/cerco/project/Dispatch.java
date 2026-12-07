package com.fpetrola.cerco.project;

import com.github.javaparser.ast.body.MethodDeclaration;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * How a call to a method finds its body: in a subtype, for one declared without a body; in the type or a subtype
 * that replaces it, for a default or a concrete one; where it is written, for a static or a private one. Each way
 * knows its methods; the first that fits a method is its way.
 */
public enum Dispatch {
  /** Private, static or not: no subtype sees it. */
  PRIVATE(MethodDeclaration::isPrivate),
  /** Static: bound to the type that declares it. */
  STATIC(MethodDeclaration::isStatic),
  /** Declared without a body for every subtype to give one. */
  ABSTRACT(method -> method.getBody().isEmpty()),
  /** An interface's method with a body a subtype may replace. */
  DEFAULT(MethodDeclaration::isDefault),
  /** A method with a body a subtype may override. */
  CONCRETE(method -> true);

  private final Predicate<MethodDeclaration> fits;

  Dispatch(Predicate<MethodDeclaration> fits) {
    this.fits = fits;
  }

  /** Whether this is an interface's default, which every implementation gets unless it writes its own. */
  public boolean byDefault() {
    return this == DEFAULT;
  }

  /** The way a call to that method is dispatched. */
  public static Dispatch of(MethodDeclaration method) {
    return Stream.of(values()).filter(way -> way.fits.test(method)).findFirst().orElse(CONCRETE);
  }
}
