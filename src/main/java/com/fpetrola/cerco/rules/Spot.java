package com.fpetrola.cerco.rules;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.Optional;

/** A node where a rule saw something: the line it begins on and the member it sits in, as the baseline names it. */
record Spot(Node node) {

  /** The line the node begins on, or the first line when the parser could not say. */
  int line() {
    return node.getBegin().map(position -> position.line).orElse(1);
  }

  /** The member the node sits in: {@code Type.method(Params)}, or {@code Type} outside any method. */
  String member() {
    Optional<CallableDeclaration> callable = node.findAncestor(CallableDeclaration.class);
    return callable.map(one -> new Method(one).member()).orElseGet(this::type);
  }

  /** The nearest type the node belongs to, by its qualified name when it has one. */
  String type() {
    return node.findAncestor(TypeDeclaration.class).map(type -> new DeclaredType(type).name()).orElse("<file>");
  }

  /** The direct parent of the node when it is of that kind; empty otherwise. */
  <N extends Node> Optional<N> parent(Class<N> kind) {
    Node parent = node.getParentNode().orElse(node);
    return node.findAncestor(kind, ancestor -> ancestor == parent);
  }

  /** Whether the node sits in the `equals` its type declares, where asking the type is what the language asks for. */
  boolean insideEquals() {
    return node.findAncestor(MethodDeclaration.class)
        .filter(method -> ObjectProtocol.EQUALS.names(method.getNameAsString())).isPresent();
  }
}
