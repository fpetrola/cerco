package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Declared;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.HashMap;
import java.util.Map;

/**
 * A project rule whose findings sit each at a type of the project, which the index knows without lines: it keeps the
 * line each type is declared at, and finds at the type under its qualified name.
 */
abstract class TypeLineRule extends ProjectRule<Map<String, Integer>> {

  protected TypeLineRule(RuleCard card) {
    super(card);
  }

  @Override
  protected final Map<String, Integer> start() {
    return new HashMap<>();
  }

  @Override
  protected final void gather(ParsedFile file, CompilationUnit unit, Map<String, Integer> lines) {
    unit.findAll(TypeDeclaration.class).forEach(type -> lines.put(new DeclaredType(type).name(),
        new Spot(type).line()));
  }

  /** A finding at a type, keyed by its file and qualified name. */
  protected Finding at(Declared type, Map<String, Integer> lines, String detail) {
    return Key.of(type.file(), type.qualified()).finding(id(), lines.getOrDefault(type.qualified(), 1), detail);
  }
}
