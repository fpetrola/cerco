package com.fpetrola.cerco.rules;

import com.github.javaparser.ast.body.TypeDeclaration;

/** A type declaration, named as the baseline remembers it: by its qualified name when it has one. */
record DeclaredType(TypeDeclaration<?> declaration) {

  String name() {
    return declaration.getFullyQualifiedName().orElse(declaration.getNameAsString());
  }
}
