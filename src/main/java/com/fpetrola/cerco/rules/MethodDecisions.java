package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.MethodShape;
import com.fpetrola.cerco.model.MissingModel;

/** method-decisions: a ceiling of the OOP grammar, candidate. Counts if, conditional, case, loop and each && or ||. */
public final class MethodDecisions extends GrammarCeiling {
  private static final int CEILING = 4;

  public MethodDecisions() {
    super(said(CEILING), CEILING,
        new MethodCeiling("decisions", MethodShape::decisions, callable -> true)::measured);
  }

  /** What the rule says of itself, at this ceiling. */
  private static RuleCard said(int ceiling) {
    return new RuleCard("method-decisions",
        "polymorphism decides: a method chooses little",
        "a method with more than " + ceiling + " decisions decides "
            + "by itself what objects of different kinds could each answer",
        "move each branch to the object whose kind it tests, or name the decision as a type of its own",
        new Diagnosis("part1() and part2() each with half the conditions",
            new Hypothesis(MissingModel.VARIATION_AS_DATA, "the method tests a kind or a state to choose what to do",
                "a type per variant that answers the operation itself")));
  }
}
