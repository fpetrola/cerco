package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.expr.MethodCallExpr;
import java.util.List;

/**
 * {@code orElse(null)}: an Optional turned back into a nullable reference, so the absence travels on as null.
 * Adopted from the OOP grammar in 0.37.0 (absence with an alternative).
 */
public final class OptionalToNull extends FoundInPlaceRule {
  private static final String SPOT = "orElse(null)";

  public OptionalToNull() {
    super(new RuleCard("optional-to-null",
        "an absence is decided where it is born, not handed on as null",
        "orElse(null) turns an Optional back into a reference that may be null: whoever gets it must check, "
            + "and the type no longer says so",
        "decide here what no answer means (orElseGet, ifPresentOrElse, map), or hand on the Optional itself",
        new AbsenceDodged().diagnosis()));
  }

  @Override
  protected List<Finding> sites(ParsedFile file, CompilationUnit unit) {
    return unit.findAll(MethodCallExpr.class, this::toNull).stream().map(call -> {
      String member = new Spot(call).member();
      return finding(file, call, "`" + clipped(call.toString()) + "` turns the absence back into null, in " + member,
          member, SPOT);
    }).toList();
  }

  private boolean toNull(MethodCallExpr call) {
    return call.getNameAsString().equals("orElse") && call.getArguments().size() == 1
        && call.getArgument(0).isNullLiteralExpr() && call.getScope().isPresent();
  }
}
