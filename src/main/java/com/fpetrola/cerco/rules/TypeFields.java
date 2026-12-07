package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.TypeShape;
import com.fpetrola.cerco.model.MissingModel;

/** type-fields: a ceiling of the OOP grammar, candidate. Instance fields and record components, not static ones. */
public final class TypeFields extends GrammarCeiling {
  private static final int CEILING = 8;

  public TypeFields() {
    super(said(CEILING), CEILING, new TypeCeiling("fields", TypeShape::fields)::measures);
  }

  /** What the rule says of itself, at this ceiling. */
  private static RuleCard said(int ceiling) {
    return new RuleCard("type-fields",
        "cohesion: an object keeps what one concept needs",
        "a type whose instances hold more than " + ceiling + " fields keeps several concepts that share a name",
        "group the fields that are used together into the object they form, and move the methods that use them "
            + "there",
        new Diagnosis("the fields moved into a Map, or into a holder with getters and nothing else",
            new Hypothesis(MissingModel.CONCEPT_WITHOUT_A_CLASS, "some fields always go together",
                "a type for each group, with the methods that use it")));
  }
}
