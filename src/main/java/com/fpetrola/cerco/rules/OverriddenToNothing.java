package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Where;
import com.github.javaparser.ast.CompilationUnit;
import com.fpetrola.cerco.project.Body;
import com.fpetrola.cerco.project.Operation;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.List;

/**
 * A method that overrides another with nothing, or only to refuse: the type inherits a promise it does not keep.
 * Candidate from the plan of model smells (refused bequest; Riel: a derived class must not override with a NOP).
 */
public final class OverriddenToNothing extends PlacesRule<OverriddenToNothing.Site> {

  /** One method that does nothing or only refuses: where, its name and arity, the type it is in, and its body. */
  public record Site(Where where, String method, int arguments, String type, Body body) implements Place {

    /** Whether it cancels or refuses what that method of a supertype does. */
    boolean breaks(Operation promised) {
      return body.breaks(promised.body());
    }
  }

  private static final RuleCard CARD = new RuleCard("overridden-to-nothing",
      "a subtype does everything its supertype promises: whoever holds one can use it as the other",
      "a method that overrides one a supertype of the project declares only throws, or is empty where the "
          + "supertype's did something: the type inherits an operation it does not have, and every holder of the "
          + "supertype may call what does nothing or fails",
      "split the supertype: what every subtype does stays, and the operation only some have goes to a type "
          + "of their own; or hold the other object instead of extending it",
      new Diagnosis("a default method in the interface that does nothing, so that nobody has to write the "
          + "empty one",
          new Hypothesis(MissingModel.HIERARCHY_WITHOUT_IS_A,
              "a subtype answers an inherited operation with nothing, or by refusing",
              "a narrower supertype for what all of them do, and a type of their own for the rest")));

  public OverriddenToNothing() {
    super(CARD);
  }

  @Override
  protected void gather(ParsedFile file, CompilationUnit unit, List<Site> sites) {
    unit.findAll(MethodDeclaration.class, this::refuses).forEach(method -> sites.add(new Site(where(file, method,
        new Method(method).member()), method.getNameAsString(), method.getParameters().size(),
        method.findAncestor(TypeDeclaration.class).map(TypeDeclaration::getNameAsString).orElse(""),
        Body.of(method))));
  }

  /** Only what a type of the project promised: an empty callback of a library's listener is that library's width. */
  @Override
  protected List<Finding> conclude(List<Site> sites, Project project) {
    return sites.stream().flatMap(site -> project.inherited(site.type(), site.method(), site.arguments())
        .filter(inherited -> site.breaks(inherited.operation())).map(inherited -> site.finding(id(),
            site.member() + " overrides with " + site.body().override() + " what `" + inherited.type().name() + "` declares "
                + inherited.operation().body().said())).stream()).toList();
  }

  /** An inheritable method whose body is empty or only throws. */
  private boolean refuses(MethodDeclaration method) {
    return !method.isStatic() && !method.isPrivate() && Body.of(method).cancels();
  }
}
