package com.fpetrola.cerco.measure;

import com.github.javaparser.ast.body.MethodDeclaration;

/** What every object answers in Java, by name and arity: implementing it is no behaviour of the type's own. */
public enum ObjectProtocol {
  EQUALS("equals", 1), HASH_CODE("hashCode", 0), TO_STRING("toString", 0);

  private final String name;
  private final int arity;

  ObjectProtocol(String name, int arity) {
    this.name = name;
    this.arity = arity;
  }

  /** Whether a method is this one of the object protocol. */
  public boolean covers(MethodDeclaration method) {
    return name.equals(method.getNameAsString()) && arity == method.getParameters().size();
  }
}
