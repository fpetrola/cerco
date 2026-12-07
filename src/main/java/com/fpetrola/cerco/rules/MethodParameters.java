package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.MethodShape;
import com.fpetrola.cerco.model.MissingModel;

/** method-parameters: a ceiling of the OOP grammar, candidate. Methods only: a constructor is measured apart. */
public final class MethodParameters extends GrammarCeiling {
  private static final int CEILING = 4;

  public MethodParameters() {
    super(said(CEILING), CEILING,
        new MethodCeiling("parameters", MethodShape::parameters,
            callable -> callable.isMethodDeclaration())::measured);
  }

  /** What the rule says of itself, at this ceiling. */
  private static RuleCard said(int ceiling) {
    return new RuleCard("method-parameters",
        "a message names few things: what travels together is an object",
        "a method with more than " + ceiling + " parameters takes "
            + "things that travel together and have no type of their own",
        "name the group the parameters form and pass it as one object that does something with them",
        new Diagnosis("a parameter object that only holds the same values, with getters and nothing else",
            new Hypothesis(MissingModel.CONCEPT_WITHOUT_A_CLASS, "several parameters always travel together",
                "a type for the group, with the behaviour that uses them")));
  }
}
