package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.FoundHarvest;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Where;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import java.util.List;

/**
 * A rule that keeps what it saw in each file and answers at the end, when the project is whole and can say whose a
 * type or a method is. What it keeps is its own and holds no syntax tree, so a run has one tree alive at a time.
 *
 * @param <S> what the rule remembers between files
 */
public abstract class GatheringRule<S> extends CardedRule {
  protected GatheringRule(RuleCard card) {
    super(card);
  }

  @Override
  public final Inspection inspection(Project project) {
    return new CollectingRun<>(start(), (file, state) -> file.unit().ifPresent(unit -> gather(file, unit, state)),
        (use, state) -> use.unit().ifPresent(unit -> overhear(unit, state)),
        state -> new FoundHarvest(conclude(state, project).stream().map(card()::settle).toList()));
  }

  protected abstract S start();

  protected abstract void gather(ParsedFile file, CompilationUnit unit, S state);

  /** What a test of the project says about who uses what; nothing, for most rules. */
  protected void overhear(CompilationUnit test, S state) {
  }

  protected abstract List<Finding> conclude(S state, Project project);

  /** A finding at a node, keyed under its file as the baseline remembers it. */
  protected Finding finding(ParsedFile file, Node node, String detail, String... spot) {
    return Key.of(file.name(), spot).finding(id(), new Spot(node).line(), detail);
  }

  /** Where a node sits in a file, under the member the baseline names it by. */
  protected Where where(ParsedFile file, Node node, String member) {
    return new Where(file.name(), new Spot(node).line(), member);
  }

  protected String clipped(String text) {
    String flat = text.replaceAll("\\s+", " ");
    return flat.length() <= 70 ? flat : flat.substring(0, 67) + "...";
  }
}
