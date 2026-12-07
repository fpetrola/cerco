package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Bookkeeping;
import com.fpetrola.cerco.model.Ceilinged;
import com.fpetrola.cerco.model.Measure;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.List;
import java.util.function.Function;

/**
 * A ceiling of the OOP grammar: a fixed number, a constant of the rule and not a setting, over one measure of the
 * {@code measure} package. What each ceiling adds is its card and what it measures.
 */
public abstract class GrammarCeiling extends CardedRule implements BudgetRule {
  private final Ceilinged held;
  private final Function<ParsedFile, List<Measure>> measure;

  protected GrammarCeiling(RuleCard card, int ceiling, Function<ParsedFile, List<Measure>> measure) {
    super(card);
    this.held = new Ceilinged(ceiling);
    this.measure = measure;
  }

  @Override
  public final int ceiling() {
    return held.ceiling();
  }

  @Override
  public final Bookkeeping bookkeeping() {
    return held;
  }

  @Override
  public final List<Measure> measured(ParsedFile file) {
    return measure.apply(file);
  }
}
