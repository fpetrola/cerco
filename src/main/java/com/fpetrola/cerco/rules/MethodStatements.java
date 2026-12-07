package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.MethodShape;
import com.fpetrola.cerco.model.MissingModel;

/**
 * method-statements: a ceiling of the OOP grammar, candidate. Counts statements as the measure package defines them,
 * not lines.
 */
public final class MethodStatements extends GrammarCeiling {
  private static final int CEILING = 15;

  public MethodStatements() {
    super(said(CEILING), CEILING,
        new MethodCeiling("statements", MethodShape::statements, callable -> true)::measured);
  }

  /** What the rule says of itself, at this ceiling. */
  private static RuleCard said(int ceiling) {
    return new RuleCard("method-statements",
        "cohesion: a method does one thing, and says which in its name",
        "a method with more than " + ceiling + " statements does several steps that each deserve a name; a "
            + "stream chain is one statement, so the count is of steps, not of lines",
        "extract each step into a method named for what it does; if the steps share many locals, they are an "
            + "object",
        new Diagnosis("part1() and part2() that pass each other everything",
            new Hypothesis(MissingModel.PROCEDURE_INSTEAD_OF_MODEL, "the method narrates steps",
                "a method per step named by what it does, or an object for the steps that share locals")));
  }
}
