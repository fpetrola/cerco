package com.fpetrola.cerco.project;

import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The shape of what a method does, as far as telling what an override keeps or cancels: no body at all, an empty one,
 * one that only throws, one that only answers a literal, or anything else. Each shape knows itself; the first that
 * fits a method is its shape.
 */
public enum Body {
  /** Abstract, or an interface method without a default. */
  ABSENT(body -> body.isEmpty()),
  /** A body with no statement. */
  EMPTY(body -> body.filter(NodeList::isEmpty).isPresent()),
  /** A body whose only statement throws. */
  THROWS(body -> only(body).filter(Statement::isThrowStmt).isPresent()),
  /** A body whose only statement returns a literal, signed or not. */
  CONSTANT(body -> only(body).flatMap(Statement::toReturnStmt).flatMap(ReturnStmt::getExpression)
      .filter(Body::literal).isPresent()),
  /** Whatever else a method does. */
  OTHER(body -> true);

  private final Predicate<Optional<NodeList<Statement>>> fits;

  Body(Predicate<Optional<NodeList<Statement>>> fits) {
    this.fits = fits;
  }

  /** The shape of a method's body. */
  public static Body of(MethodDeclaration method) {
    Optional<NodeList<Statement>> statements = method.getBody().map(BlockStmt::getStatements);
    return Stream.of(values()).filter(shape -> shape.fits.test(statements)).findFirst().orElse(OTHER);
  }

  private static Optional<Statement> only(Optional<NodeList<Statement>> body) {
    return body.filter(statements -> statements.size() == 1).map(statements -> statements.get(0));
  }

  /** A literal other than null, or a literal with a sign in front. */
  private static boolean literal(Expression answer) {
    Expression bare = answer.toUnaryExpr().filter(Body::signed).map(UnaryExpr::getExpression).orElse(answer);
    return bare.isLiteralExpr() && !bare.isNullLiteralExpr();
  }

  private static boolean signed(UnaryExpr unary) {
    return unary.getOperator() == UnaryExpr.Operator.MINUS || unary.getOperator() == UnaryExpr.Operator.PLUS;
  }
}
