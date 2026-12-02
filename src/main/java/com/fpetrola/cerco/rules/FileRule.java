package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A rule that looks at one compilation unit at a time and forgets it. */
public abstract class FileRule implements Rule {
  protected final Enclosing enclosing = new Enclosing();
  private final SourceLine sourceLine = new SourceLine();

  @Override
  public Inspection inspection(Project project) {
    List<Finding> findings = new ArrayList<>();
    return new Inspection() {
      @Override
      public void visit(ParsedFile file) {
        file.unit().ifPresent(unit -> findings.addAll(inspect(file, unit)));
      }

      @Override
      public List<Finding> findings() {
        return findings.stream().map(diagnosis()::settle).toList();
      }
    };
  }

  protected abstract List<Finding> inspect(ParsedFile file, CompilationUnit unit);

  protected Finding finding(ParsedFile file, Node node, String detail, String... spot) {
    return Key.of(file.name(), spot).finding(id(), line(node), detail);
  }

  protected int line(Node node) {
    return sourceLine.of(node);
  }

  /** Who the call is made on; empty for a type calling itself (no receiver, this or super). */
  protected Optional<String> receiver(MethodCallExpr call) {
    return call.getScope().filter(scope -> !scope.isThisExpr() && !scope.isSuperExpr()).map(Expression::toString);
  }

  protected String clipped(String text) {
    String flat = text.replaceAll("\\s+", " ");
    return flat.length() <= 70 ? flat : flat.substring(0, 67) + "...";
  }
}
