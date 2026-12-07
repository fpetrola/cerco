package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.ReturnStmt;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A method answering int, long or String that returns a negative literal or "" in one place and something else in
 * another: a value of the type means "none", and every caller must know which. Candidate of the OOP grammar
 * (absence with an alternative). orElse("") is not one: there the absence is decided where it is born.
 */
public final class SentinelReturned extends FoundInPlaceRule {
  private static final Set<String> ANSWERS = Set.of("int", "long", "String");

  public SentinelReturned() {
    super(new RuleCard("sentinel-returned",
        "an absence is decided where it is born, not encoded as a value of the answer's type",
        "a method answers -1 (or another negative literal) or \"\" when it has no answer and a real value "
            + "otherwise: every caller must know the sentinel and test for it",
        "answer an Optional, or take what to do when there is no answer (a default, a callback), or give the "
            + "case of no answer an object of its own",
        new AbsenceDodged().diagnosis()));
  }

  @Override
  protected List<Finding> sites(ParsedFile file, CompilationUnit unit) {
    return unit.findAll(MethodDeclaration.class, method -> ANSWERS.contains(method.getTypeAsString())).stream()
        .flatMap(method -> sentinel(method).stream().map(literal -> {
          String member = new Method(method).member();
          return finding(file, method, member + " answers " + literal + " when it has no answer, and an answer "
              + "otherwise", member, literal);
        })).toList();
  }

  /** The sentinel a method returns along with other values: the first such literal, when it has another return. */
  private Optional<String> sentinel(MethodDeclaration method) {
    List<String> returned = method.findAll(ReturnStmt.class, ret -> own(ret, method)).stream()
        .map(ret -> ret.getExpression().map(Expression::toString).orElse("")).toList();
    List<String> sentinels = method.findAll(ReturnStmt.class, ret -> own(ret, method)).stream()
        .flatMap(ret -> ret.getExpression().filter(this::sentinel).stream()).map(Expression::toString).toList();
    return sentinels.stream().filter(literal -> returned.stream().anyMatch(other -> !other.equals(literal)))
        .findFirst();
  }

  /** A return of the method itself, not of a lambda or a class inside it. */
  private boolean own(ReturnStmt ret, MethodDeclaration method) {
    return ret.findAncestor(MethodDeclaration.class).filter(found -> found == method).isPresent()
        && ret.findAncestor(LambdaExpr.class).filter(method::isAncestorOf).isEmpty();
  }

  /** A negative number literal, or the empty string. */
  private boolean sentinel(Expression answer) {
    boolean negative = answer.toUnaryExpr().filter(unary -> unary.getOperator() == UnaryExpr.Operator.MINUS)
        .map(UnaryExpr::getExpression).filter(Expression::isLiteralExpr).isPresent();
    boolean empty = answer.toStringLiteralExpr().filter(text -> text.getValue().isEmpty()).isPresent();
    return negative || empty;
  }
}
