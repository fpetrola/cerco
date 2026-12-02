package com.fpetrola.cerco.rules;

import com.github.javaparser.ast.Node;

/** The line a node begins on in its source, or the first line when the parser could not say. */
final class SourceLine {

  int of(Node node) {
    return node.getBegin().map(position -> position.line).orElse(1);
  }
}
