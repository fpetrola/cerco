package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.FoundHarvest;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Where;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import java.util.List;
import java.util.Optional;

/**
 * A rule that keeps what it saw in each file and answers at the end, when the project is whole and can say whose a
 * type or a method is. What it keeps is its own and holds no syntax tree, so a run has one tree alive at a time.
 *
 * @param <S> what the rule remembers between files
 */
public abstract class GatheringRule<S> extends CardedRule {
  protected final Enclosing enclosing = new Enclosing();
  private final SourceLine sourceLine = new SourceLine();

  protected GatheringRule(RuleCard card) {
    super(card);
  }

  @Override
  public final Inspection inspection(Project project) {
    return new CollectingRun<>(start(), (file, state) -> file.unit().ifPresent(unit -> gather(file, unit, state)),
        (use, state) -> use.unit().ifPresent(unit -> overhear(unit, state)),
        state -> new FoundHarvest(id(), conclude(state, project).stream().map(card()::settle).toList()));
  }

  protected abstract S start();

  protected abstract void gather(ParsedFile file, CompilationUnit unit, S state);

  /** What a test of the project says about who uses what; nothing, for most rules. */
  protected void overhear(CompilationUnit test, S state) {
  }

  protected abstract List<Finding> conclude(S state, Project project);

  /** A finding at a node, keyed under its file as the baseline remembers it. */
  protected Finding finding(ParsedFile file, Node node, String detail, String... spot) {
    return Key.of(file.name(), spot).finding(id(), line(node), detail);
  }

  protected int line(Node node) {
    return sourceLine.of(node);
  }

  /** Where a node sits in a file, under the member the baseline names it by. */
  protected Where where(ParsedFile file, Node node, String member) {
    return new Where(file.name(), line(node), member);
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
