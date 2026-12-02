package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.expr.AnnotationExpr;
import java.util.List;

/** Telling the compiler to look away: a design problem it saw and the code decided to keep. */
public final class SuppressedWarning extends FoundInPlaceRule {

  private static final RuleCard CARD = new RuleCard("no-suppressed-warning",
      "honesty: the compiler's warnings are findings too",
      "@SuppressWarnings silences unchecked casts, raw types and the rest at the one place that could fix them; "
          + "the problem stays and stops being visible",
      "fix what the compiler warned about: type the collection, drop the raw type, remove the unused member; "
          + "where a library forces a raw type, wrap it once in a typed class of your own at the boundary");

  public SuppressedWarning() {
    super(CARD);
  }

  @Override
  protected List<Finding> sites(ParsedFile file, CompilationUnit unit) {
    return unit.findAll(AnnotationExpr.class).stream()
        .filter(annotation -> annotation.getNameAsString().equals("SuppressWarnings"))
        .map(annotation -> finding(file, annotation,
            "`" + clipped(annotation.toString()) + "` on " + new Spot(annotation).member(),
                new Spot(annotation).member(), clipped(annotation.toString())))
        .toList();
  }
}
