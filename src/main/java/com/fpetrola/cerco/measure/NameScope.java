package com.fpetrola.cerco.measure;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.Statement;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The names a callable binds itself (parameters, locals, lambda and catch parameters, patterns), each with the part
 * of the code where it holds, and the fields of the type around it. A bare name is the object's when no binding of
 * the callable holds where it is written and it is a field the type declares, or is spelt in lower case and does not
 * start a qualified name of a type ({@code java.util.Optional}). Types and others' constants are spelt in upper case.
 */
final class NameScope {
  /** One name and the node it holds in. */
  private record Binding(String name, Node scope) {

    /** Whether a bare name written somewhere is this one. */
    boolean holds(NameExpr written) {
      return name.equals(written.getNameAsString()) && scope.isAncestorOf(written);
    }
  }

  private final List<Binding> bindings;
  private final Set<String> fields;

  NameScope(CallableDeclaration<?> callable) {
    this.bindings = Stream.of(
        callable.findAll(Parameter.class).stream().map(one -> new Binding(one.getNameAsString(), parent(one))),
        callable.findAll(VariableDeclarator.class).stream().map(one -> new Binding(one.getNameAsString(),
            declaring(one))),
        callable.findAll(TypePatternExpr.class).stream().map(one -> new Binding(one.getNameAsString(),
            statementAround(one)))).flatMap(found -> found).toList();
    this.fields = callable.getParentNode().stream().flatMap(type -> type.findAll(FieldDeclaration.class,
            field -> field.getParentNode().filter(parent -> parent == type).isPresent()).stream())
        .flatMap(field -> field.getVariables().stream())
        .map(VariableDeclarator::getNameAsString).collect(Collectors.toSet());
  }

  /** Whether a bare name is held by a binding of the callable where it is written. */
  boolean binds(NameExpr name) {
    return bindings.stream().anyMatch(binding -> binding.holds(name));
  }

  /** Whether a bare name means something of the object: not bound here, and not a type or another's constant. */
  boolean ofTheObject(NameExpr name) {
    String spelt = name.getNameAsString();
    return !binds(name) && (fields.contains(spelt) || (lower(spelt) && !packaged(name)));
  }

  /** Whether a bare name starts a qualified name that reaches a type, as {@code java} in {@code java.util.List}. */
  private boolean packaged(NameExpr name) {
    Node at = name;
    Optional<FieldAccessExpr> above = qualifying(at);
    while (above.isPresent()) {
      if (!lower(above.get().getNameAsString())) {
        return true;
      }
      at = above.get();
      above = qualifying(at);
    }
    return false;
  }

  /** The field access a node is the scope of. */
  private Optional<FieldAccessExpr> qualifying(Node scope) {
    return scope.findAncestor(FieldAccessExpr.class).filter(access -> access.getScope() == scope);
  }

  private boolean lower(String spelt) {
    return Character.isLowerCase(spelt.charAt(0));
  }

  private Node parent(Node node) {
    return node.getParentNode().orElse(node);
  }

  /** A local holds in the block its statement sits in; one declared by a for, a try or a field, in that. */
  private Node declaring(VariableDeclarator local) {
    Node declaration = parent(local);
    return local.findAncestor(ExpressionStmt.class).filter(statement -> statement.getExpression() == declaration)
        .map(this::parent).orElse(parent(declaration));
  }

  /** A pattern holds, at least, in the code around the statement it is tested in. */
  private Node statementAround(Node pattern) {
    return pattern.findAncestor(Statement.class).map(this::parent).orElse(parent(pattern));
  }
}
