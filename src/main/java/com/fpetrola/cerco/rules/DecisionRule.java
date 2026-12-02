package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * A rule that catches code deciding over a set of values (switches, type codes, chains, enum constants tested from
 * outside): whatever the construct, what such a decision hides is the same, so the family says it once, and reads
 * each decision against the project when the run ends.
 */
public abstract class DecisionRule extends SiteRule<Decision> {
  // Members' CARDs leave the diagnosis empty: the family fills it in.
  private static final String DISGUISES = "a map of lambdas keyed by the same constants, a chain of "
      + "Optional.or, or the switch split in two: the same decision in another place";
  private final DecisionDiagnosis suspected;

  /** A rule of the family, saying what it catches; what the decision hides is the family's to say. */
  protected DecisionRule(RuleCard said) {
    this(said, new DecisionDiagnosis());
  }

  private DecisionRule(RuleCard said, DecisionDiagnosis suspected) {
    super(said.diagnosed(new Diagnosis(suspected.hypotheses(), DISGUISES)));
    this.suspected = suspected;
  }

  /** The decisions of a file this rule catches, each with what will be needed to read it. */
  protected abstract List<Decision> decisions(ParsedFile file, CompilationUnit unit, DecisionReader reader);

  @Override
  protected final List<Decision> sites(ParsedFile file, CompilationUnit unit) {
    return decisions(file, unit, new DecisionReader(unit));
  }

  @Override
  protected final Finding found(Decision decision) {
    return decision.finding();
  }

  @Override
  protected final Function<Decision, Optional<Reading>> reader(List<Decision> decisions, Project project) {
    return decision -> suspected.read(decision, project);
  }
}
