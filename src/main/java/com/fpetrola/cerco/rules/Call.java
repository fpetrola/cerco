package com.fpetrola.cerco.rules;

import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import java.util.Optional;

/** A method call as the rules read it: its name, how many it passes, and who it is made on. */
record Call(MethodCallExpr expression) {

  String name() {
    return expression.getNameAsString();
  }

  int arity() {
    return expression.getArguments().size();
  }

  Overload overload() {
    return new Overload(name(), arity());
  }

  /** Who the call is made on; empty for a type calling itself (no receiver, this or super). */
  Optional<String> receiver() {
    return expression.getScope().filter(scope -> !scope.isThisExpr() && !scope.isSuperExpr())
        .map(Expression::toString);
  }

  /** A call with no receiver or made on `this`: the object talking to itself. */
  boolean onItself() {
    return expression.getScope().map(Expression::isThisExpr).orElse(true);
  }

  /** One value handed to a setter of that variant. */
  boolean sets(Accessor setter) {
    return setter.names(name()) && arity() == 1;
  }

  /** `a.equals(b)`: one object compared with another. */
  boolean compares() {
    return ObjectProtocol.EQUALS.names(name()) && arity() == 1;
  }

  /** `x.getClass()`: an object asked for its class. */
  boolean asksItsClass() {
    return ObjectProtocol.GET_CLASS.names(name()) && arity() == 0;
  }

  /** `Type.class.cast(x)` or `kind.cast(x)`: a cast spelled as a call. */
  boolean casts() {
    return ObjectProtocol.CAST.names(name()) && arity() == 1 && expression.getScope().isPresent();
  }
}
