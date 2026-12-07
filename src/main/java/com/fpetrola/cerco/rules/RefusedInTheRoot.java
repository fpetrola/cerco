package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Where;
import com.fpetrola.cerco.project.Body;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.List;
import java.util.Set;

/**
 * A method that only throws, in a type the project extends, overriding nothing of the project: the root hands down an
 * operation it says nobody has. Candidate of the OOP grammar (conformity); its other half is overridden-to-nothing.
 */
public final class RefusedInTheRoot extends PlacesRule<RefusedInTheRoot.Site> {

  /** One method that only throws: where, its name and arity, and the type it is in. */
  public record Site(Where where, String method, int arguments, String type) implements Place {
  }

  private static final RuleCard CARD = new RuleCard("refused-in-the-root",
      "a supertype promises only what it and every subtype do",
      "a method of a type the project extends only throws, and overrides nothing of the project: every subtype "
          + "inherits an operation that fails unless it overrides it",
      "declare the method abstract, so that each subtype must say what it does; or move it down to the subtypes "
          + "that have it",
      new Diagnosis("the throw replaced by an empty body or by return null",
          new Hypothesis(MissingModel.HIERARCHY_WITHOUT_IS_A,
              "a root refuses an operation some of its subtypes do not have",
              "an abstract method, or a narrower type for the subtypes that have it")));

  public RefusedInTheRoot() {
    super(CARD);
  }

  @Override
  protected void gather(ParsedFile file, CompilationUnit unit, List<Site> sites) {
    unit.findAll(MethodDeclaration.class, this::refuses).forEach(method -> sites.add(new Site(where(file, method,
        new Method(method).member()), method.getNameAsString(), method.getParameters().size(),
        method.findAncestor(TypeDeclaration.class).map(TypeDeclaration::getNameAsString).orElse(""))));
  }

  /** Only in a type the project extends, and only where it does not override something of the project. */
  @Override
  protected List<Finding> conclude(List<Site> sites, Project project) {
    return sites.stream().filter(site -> project.inherited(site.type(), site.method(), site.arguments()).isEmpty())
        .flatMap(site -> refused(site, project.directlyBelow(site.type())).stream()).toList();
  }

  private List<Finding> refused(Site site, Set<String> below) {
    return below.isEmpty() ? List.of() : List.of(site.finding(id(), site.member() + " refuses what `" + site.type()
        + "` hands down to " + String.join(", ", below)));
  }

  /** An inheritable method whose only statement throws. */
  private boolean refuses(MethodDeclaration method) {
    return !method.isStatic() && !method.isPrivate() && Body.of(method).refuses();
  }
}
