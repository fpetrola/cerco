package com.fpetrola.cerco.measure;

import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import java.util.Optional;

/**
 * The one call a method or constructor is made of, and whom it goes to: the object itself (no receiver, or this), one
 * of its fields (a bare name of the object, as {@link NameScope} tells, or this.field), or anyone else. A call on
 * super goes to the inherited code, not to the object as it answers: it is not a forward. A constructor made of one
 * call forwards too; whoever counts forwards of methods leaves constructors out.
 */
final class Forwarding {
  private final CallableDeclaration<?> callable;
  private final NameScope bindings;

  Forwarding(CallableDeclaration<?> callable, NameScope bindings) {
    this.callable = callable;
    this.bindings = bindings;
  }

  MethodShape.Forward target() {
    return call().map(this::receiver).orElse(MethodShape.Forward.NONE);
  }

  private MethodShape.Forward receiver(MethodCallExpr call) {
    Optional<Expression> scope = call.getScope();
    if (scope.filter(Expression::isThisExpr).isPresent() || scope.isEmpty()) {
      return MethodShape.Forward.SELF;
    }
    return scope.filter(this::field).map(field -> MethodShape.Forward.FIELD).orElse(MethodShape.Forward.NONE);
  }

  private boolean field(Expression receiver) {
    boolean named = receiver.toNameExpr().filter(bindings::ofTheObject).isPresent();
    boolean ofThis = receiver.toFieldAccessExpr().map(FieldAccessExpr::getScope).filter(Expression::isThisExpr)
        .isPresent();
    return named || ofThis;
  }

  /** The call that is the only statement, alone or answered. */
  private Optional<MethodCallExpr> call() {
    Optional<Statement> only = body().filter(block -> block.getStatements().size() == 1)
        .map(block -> block.getStatement(0));
    Optional<Expression> done = only.flatMap(Statement::toExpressionStmt).map(ExpressionStmt::getExpression);
    Optional<Expression> answered = only.flatMap(Statement::toReturnStmt).flatMap(ReturnStmt::getExpression);
    return done.or(() -> answered).flatMap(Expression::toMethodCallExpr);
  }

  private Optional<BlockStmt> body() {
    return callable.toMethodDeclaration().flatMap(method -> method.getBody())
        .or(() -> callable.toConstructorDeclaration().map(constructor -> constructor.getBody()));
  }
}
