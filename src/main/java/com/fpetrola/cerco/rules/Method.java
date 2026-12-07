package com.fpetrola.cerco.rules;

import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.type.Type;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** A method or a constructor as the rules read it: what the baseline names it, where it is, what it takes. */
record Method(CallableDeclaration<?> declaration) {
  private static final String OVERRIDE = "Override";
  private static final String INT = "int";

  /** {@code Type.method(Params)}: the member as the baseline remembers it. */
  String member() {
    return new Spot(declaration).type() + "." + declaration.getSignature().asString();
  }

  Overload overload() {
    return new Overload(declaration.getNameAsString(), declaration.getParameters().size());
  }

  /** Whether it says it overrides, with {@code @Override}. */
  boolean overrides() {
    return declaration.isAnnotationPresent(OVERRIDE);
  }

  /** A setter of that variant: the name, and one parameter. */
  boolean sets(Accessor setter) {
    return setter.names(declaration.getNameAsString()) && declaration.getParameters().size() == 1;
  }

  /**
   * The simple name of the type that declares it, when a named type does: nothing for a method of an anonymous class
   * or of the body of an enum constant. Each of those is a subtype the project's index does not hold: the constant's
   * body overrides its own enum, which no query by supertypes of the enum sees, so it is left out rather than judged
   * as the enum's.
   */
  Optional<String> ownType() {
    return declaration.getParentNode().flatMap(parent -> declaration.findAncestor(TypeDeclaration.class)
        .filter(type -> type == parent)).map(TypeDeclaration::getNameAsString);
  }

  int line() {
    return new Spot(declaration).line();
  }

  /** The line its closing brace is on. */
  int lastLine() {
    return declaration.getEnd().map(position -> position.line).orElse(line());
  }

  /** The names of the parameters it takes as a primitive int, what a position is passed as. */
  Set<String> intParameters() {
    return declaration.getParameters().stream().filter(parameter -> writesInt(parameter.getType()))
        .map(Parameter::getNameAsString).collect(Collectors.toSet());
  }

  /** Whether it is a method that answers a primitive int. */
  boolean answersInt() {
    return declaration.toMethodDeclaration().filter(method -> writesInt(method.getType())).isPresent();
  }

  private boolean writesInt(Type type) {
    return type.asString().equals(INT);
  }
}
