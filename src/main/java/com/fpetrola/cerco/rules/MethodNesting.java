package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.MethodShape;
import com.fpetrola.cerco.model.MissingModel;

/**
 * method-nesting: a ceiling of the OOP grammar, candidate. Counts the depth of control structures and lambdas with a
 * block; else if goes no deeper.
 */
public final class MethodNesting extends GrammarCeiling {
  private static final int CEILING = 3;

  public MethodNesting() {
    super(said(CEILING), CEILING,
        new MethodCeiling("levels of nesting", MethodShape::nesting, callable -> true)::measured);
  }

  /** What the rule says of itself, at this ceiling. */
  private static RuleCard said(int ceiling) {
    return new RuleCard("method-nesting",
        "cohesion: a method does one thing, and says which in its name",
        "a method with more than " + ceiling + " levels of nesting "
            + "hides a step inside another, each of which deserves a name",
        "extract the inner step into a method named for what it does, or let the object it walks do it",
        new Diagnosis("the inner loop moved to a private method that takes every local of the outer one",
            new Hypothesis(MissingModel.PROCEDURE_INSTEAD_OF_MODEL, "a loop or a condition holds another step",
                "a method for the inner step, or a method of the object walked")));
  }
}
