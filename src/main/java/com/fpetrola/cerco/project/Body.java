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
  ABSENT("with no body", body -> body.isEmpty()),
  /** A body with no statement. */
  EMPTY("with an empty body", body -> body.filter(NodeList::isEmpty).isPresent()),
  /** A body whose only statement throws. */
  THROWS("only throwing", body -> only(body).filter(Statement::isThrowStmt).isPresent()),
  /** A body whose only statement returns a literal, signed or not. */
  CONSTANT("answering a constant", body -> only(body).flatMap(Statement::toReturnStmt).flatMap(ReturnStmt::getExpression)
      .filter(Body::literal).isPresent()),
  /** Whatever else a method does. */
  OTHER("with a body", body -> true);

  private final String said;
  private final Predicate<Optional<NodeList<Statement>>> fits;

  Body(String said, Predicate<Optional<NodeList<Statement>>> fits) {
    this.said = said;
    this.fits = fits;
  }

  /** How a finding says what a method with this body does: "declares it ..." reads with it. */
  public String said() {
    return said;
  }

  /** Whether a method with this body does something its overrider would cancel by doing nothing. */
  public boolean doesSomething() {
    return this == CONSTANT || this == OTHER;
  }

  /** Whether a method with this body has no statement. */
  public boolean empty() {
    return this == EMPTY;
  }

  /** Whether a method with this body only refuses. */
  public boolean refuses() {
    return this == THROWS;
  }

  /** Whether a method with this body does nothing or only refuses: what overriding to nothing means. */
  public boolean cancels() {
    return this == EMPTY || this == THROWS;
  }

  /** Whether overriding a method with that body by one with this body breaks it: refuses, or cancels what it did. */
  public boolean breaks(Body promised) {
    return refuses() || (this == EMPTY && promised.doesSomething());
  }

  /** What overriding with this body is, in a finding. */
  public String override() {
    return refuses() ? "a refusal" : "nothing";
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
