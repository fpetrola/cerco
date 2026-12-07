package com.fpetrola.cerco.measure;

import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import java.util.Optional;
import java.util.Set;

/**
 * The one call a method is made of, and whom it goes to: the object itself (no receiver, or this), one of its fields
 * (a name that is not a local, written in lower case, or this.field), or anyone else.
 */
final class Forwarding {
  private final CallableDeclaration<?> callable;
  private final Set<String> locals;

  Forwarding(CallableDeclaration<?> callable, Set<String> locals) {
    this.callable = callable;
    this.locals = locals;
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
    boolean named = receiver.toNameExpr().map(NameExpr::getNameAsString)
        .filter(name -> !locals.contains(name) && Character.isLowerCase(name.charAt(0))).isPresent();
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
