package com.fpetrola.cerco.rules;

import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.NameExpr;
import java.util.Optional;
import java.util.Set;

/** An expression that may name a field of the object it is written in: `field` or `this.field`. */
record FieldRef(Expression expression) {

  /** The name, written bare or through `this`; any bare name counts. */
  Optional<String> anyName() {
    return expression.toNameExpr().map(NameExpr::getNameAsString).or(this::qualified);
  }

  /** The name through `this`, or a bare one only when the method declares nothing by it (`own`). */
  Optional<String> nameNotShadowedBy(Set<String> own) {
    return qualified().or(() -> expression.toNameExpr().map(NameExpr::getNameAsString)
        .filter(name -> !own.contains(name)));
  }

  private Optional<String> qualified() {
    return expression.toFieldAccessExpr().filter(access -> access.getScope().isThisExpr())
        .map(FieldAccessExpr::getNameAsString);
  }
}
