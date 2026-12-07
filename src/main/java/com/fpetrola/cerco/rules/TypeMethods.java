package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.TypeShape;
import com.fpetrola.cerco.model.MeasuredHarvest;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.project.Project;

/**
 * type-methods: a ceiling of the OOP grammar, candidate. A facade with no instance field is not measured, and the
 * root of a hierarchy with three or more subtypes in the project is not held to it: that it is whole depends on the
 * project, so the rule runs only over the whole of it.
 */
public final class TypeMethods extends GrammarCeiling {
  private static final int CEILING = 60;
  private static final int FAMILY = 3;
  private final TypeCeiling measure;

  public TypeMethods() {
    this(new TypeCeiling("methods", TypeShape::methods));
  }

  private TypeMethods(TypeCeiling measure) {
    super(said(CEILING), CEILING, file -> measure.held(file).stream().map(TypeCeiling.Sized::measure).toList());
    this.measure = measure;
  }

  /** What the rule says of itself, at this ceiling. */
  private static RuleCard said(int ceiling) {
    return new RuleCard("type-methods",
        "cohesion: an object answers to one concept",
        "a type with instance fields and more than " + ceiling + " methods of its own answers for several concepts",
        "find the groups of methods that share fields and give each group the object it forms",
        new Diagnosis("the methods spread over a chain of superclasses, or over Part1 and Part2 that share the fields",
            new Hypothesis(MissingModel.CONCEPT_WITHOUT_A_CLASS, "groups of methods use groups of fields",
                "a type for each group")));
  }

  /** Whether the root of a family is whole depends on every file. */
  @Override
  public boolean perFile() {
    return false;
  }

  /** The measures of a whole project, but for the roots of a family of three or more. */
  @Override
  public Inspection inspection(Project project) {
    return CollectingRun.of(measure::held, sized -> new MeasuredHarvest(id(), ceiling(), sized.stream()
        .filter(one -> project.below(one.type()).size() <= FAMILY).map(TypeCeiling.Sized::measure).toList()));
  }
}
