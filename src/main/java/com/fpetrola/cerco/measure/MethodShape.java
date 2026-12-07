package com.fpetrola.cerco.measure;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.SuperExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What one method or constructor measures. Its own code only: what a local or anonymous class inside it declares is
 * measured apart, as that class's. The lambdas it writes are its own code.
 */
public final class MethodShape {
  /** Whom a method made of one call hands its work to. */
  public enum Forward { NONE, SELF, FIELD }

  private static final List<Class<? extends Node>> LOOPS = List.of(ForStmt.class, ForEachStmt.class,
      WhileStmt.class, DoStmt.class);

  private final CallableDeclaration<?> callable;

  public MethodShape(CallableDeclaration<?> callable) {
    this.callable = callable;
  }

  /** Every statement but the blocks themselves, the ones in lambdas with a block included. */
  public int statements() {
    return (int) (own(Statement.class).filter(statement -> !statement.isBlockStmt()).count()
        - own(LambdaExpr.class).filter(lambda -> !lambda.getBody().isBlockStmt()).count());
  }

  public int parameters() {
    return callable.getParameters().size();
  }

  /** Each if, conditional, case other than the default, loop, and each {@code &&} or {@code ||}. */
  public int decisions() {
    long branches = own(IfStmt.class).count() + own(ConditionalExpr.class).count()
        + own(SwitchEntry.class).filter(entry -> !entry.getLabels().isEmpty()).count();
    long loops = LOOPS.stream().mapToLong(loop -> own(loop).count()).sum();
    long junctions = own(BinaryExpr.class).filter(binary -> binary.getOperator() == BinaryExpr.Operator.AND
        || binary.getOperator() == BinaryExpr.Operator.OR).count();
    return (int) (branches + loops + junctions);
  }

  /** How deep control structures and lambdas with a block go; an {@code else if} goes no deeper, a try does not count. */
  public int nesting() {
    Set<Node> nested = structures();
    return nested.stream().mapToInt(node -> (int) above(node).filter(nested::contains).count()).max().orElse(0);
  }

  /** Whether it names this or super, calls a method with no receiver, or names something not its own local. */
  public boolean usesItsObject() {
    Set<String> locals = locals();
    return callable.findFirst(ThisExpr.class).isPresent() || callable.findFirst(SuperExpr.class).isPresent()
        || callable.findFirst(MethodCallExpr.class, call -> call.getScope().isEmpty()).isPresent()
        || callable.findFirst(NameExpr.class, name -> !locals.contains(name.getNameAsString())).isPresent();
  }

  /** Whom it hands its work to, when its only statement is one call. */
  public Forward forwards() {
    return new Forwarding(callable, locals()).target();
  }

  /** The control structures and lambdas with a block, but for an if that is the else of another. */
  private Set<Node> structures() {
    Set<Node> structures = Collections.newSetFromMap(new IdentityHashMap<>());
    Stream.of(LOOPS.stream().flatMap(this::own), own(IfStmt.class), own(SwitchStmt.class), own(SwitchExpr.class),
        own(LambdaExpr.class).filter(lambda -> lambda.getBody().isBlockStmt())).flatMap(nodes -> nodes)
        .forEach(structures::add);
    own(IfStmt.class).flatMap(branch -> branch.getElseStmt().flatMap(Statement::toIfStmt).stream())
        .forEach(structures::remove);
    return structures;
  }

  /** The names its parameters, its locals, its lambdas and its patterns bind. */
  private Set<String> locals() {
    return Stream.of(callable.findAll(Parameter.class).stream().map(Parameter::getNameAsString),
            callable.findAll(VariableDeclarator.class).stream().map(VariableDeclarator::getNameAsString),
            callable.findAll(TypePatternExpr.class).stream().map(TypePatternExpr::getNameAsString))
        .flatMap(names -> names).collect(Collectors.toSet());
  }

  /** The nodes of a kind that are this callable's own code, not that of a class declared inside it. */
  <N extends Node> Stream<N> own(Class<N> kind) {
    return callable.findAll(kind).stream().filter(mine());
  }

  private Predicate<Node> mine() {
    return node -> node.findAncestor(BodyDeclaration.class).filter(body -> body == callable).isPresent();
  }

  /** A node and its ancestors, up to this callable. */
  private Stream<Node> above(Node node) {
    return Stream.iterate(node, at -> at != callable, at -> at.getParentNode().orElse(callable));
  }
}
