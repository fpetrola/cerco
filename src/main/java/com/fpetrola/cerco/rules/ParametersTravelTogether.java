package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.model.Where;
import com.fpetrola.cerco.project.Family;
import com.fpetrola.cerco.project.Fitting;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Three or more parameters that travel together, in any order, in three or more methods of two or more types: a
 * concept without a class (Introduce Parameter Object). One finding per method that carries them, with the largest
 * group it shares; a parameter of a project type is compared by its type, not its name, so renaming does not hide
 * it. An override counts once, where its signature is declared. A group whose names are all too general (ConceptName) is no concept. Candidate of the second step of the grammar.
 */
public final class ParametersTravelTogether extends PlacesRule<Carrier> {
  private static final int FEWEST = 3;
  private static final int MOST = 9;

  private static final Hypothesis HELD = new Hypothesis(MissingModel.CONCEPT_WITHOUT_A_CLASS,
      "a type of the project already holds those parts", "take that type in each method instead of the parts");
  private static final Hypothesis NEW = new Hypothesis(MissingModel.CONCEPT_WITHOUT_A_CLASS,
      "no type of the project holds them",
      "Introduce Parameter Object: a type for the group, with what the methods do on it, taken in each method");

  private static final RuleCard CARD = new RuleCard("parameters-travel-together",
      "data that travels together is a concept with a class",
      "three or more parameters travel together in " + CarrierIndex.METHODS + " or more methods of "
          + CarrierIndex.TYPES + " or more types",
      "give the group a type that holds it, or take the type that already holds it",
      new Diagnosis("a record taken apart in each method, or the parameters reordered or renamed", HELD, NEW));

  public ParametersTravelTogether() {
    super(CARD);
  }

  @Override
  protected void gather(ParsedFile file, CompilationUnit unit, List<Carrier> carriers) {
    for (CallableDeclaration<?> callable : unit.findAll(CallableDeclaration.class,
        callable -> callable.getAnnotationByName("Override").isEmpty())) {
      List<Carrier.Part> parts = callable.getParameters().stream()
          .map(parameter -> new Carrier.Part(parameter.getType().asString(), parameter.getNameAsString())).toList();
      Optional.of(parts).filter(this::fits).ifPresent(fit -> carriers.add(carrier(file, callable, fit)));
    }
  }

  /** A method carries a group with three to nine parameters. */
  private boolean fits(List<Carrier.Part> parts) {
    return parts.size() >= FEWEST && parts.size() <= MOST;
  }

  /** The carrier at its first parameter, under the member it sits in. */
  private Carrier carrier(ParsedFile file, CallableDeclaration<?> callable, List<Carrier.Part> parts) {
    Spot spot = new Spot(callable.getParameter(0));
    return new Carrier(new Where(file.name(), spot.line(), spot.member()), callable.findAncestor(TypeDeclaration.class)
        .map(type -> new DeclaredType(type).name()).orElse(""), callable.getNameAsString(), parts);
  }

  @Override
  protected List<Finding> conclude(List<Carrier> carriers, Project project) {
    CarrierIndex groups = new CarrierIndex(carriers, project);
    return carriers.stream().filter(carrier -> carrier.declaresItself(project)).map(carrier -> groups.largest(carrier).map(group -> found(carrier, group, groups,
        project))).flatMap(Optional::stream).toList();
  }

  private Finding found(Carrier carrier, Set<String> group, CarrierIndex groups, Project project) {
    String said = String.join(", ", group);
    int methods = groups.methods(group);
    String detail = "`" + said + "` travel together in " + carrier.member() + ": " + methods + " methods of "
        + groups.types(group) + " types carry them: " + new FirstThree(groups.carrying(group)).said();
    return carrier.finding(id(), detail, said).read(read(carrier, group, methods, project));
  }

  /**
   * The type that already holds the parts by name, or a new one with a weak name. A type of the carrier's own family
   * is never the one: a chain of constructors of a family carries what its root keeps, and that root is no fix.
   */
  private Reading read(Carrier carrier, Set<String> group, int methods, Project project) {
    String carried = methods + " methods carry `" + String.join(", ", group) + "`";
    List<Carrier.Part> parts = carrier.partsIn(group, project);
    Set<String> names = parts.stream().filter(part -> !project.declares(part.type())).map(Carrier.Part::name)
        .collect(Collectors.toSet());
    Set<String> types = parts.stream().map(Carrier.Part::type).filter(project::declares).collect(Collectors.toSet());
    Optional<String> projectType = types.stream().sorted().findFirst();
    Family own = project.family(carrier.type().substring(carrier.type().lastIndexOf('.') + 1));
    return new Fitting(project).holding(names, types).stream().filter(type -> !own.holds(type.name())).findFirst()
        .map(type -> HELD.because(carried + "; " + new Suggestion(type).text() + " already holds them: take it"))
        .orElseGet(() -> NEW.because(carried + SuggestedName.group(parts.stream().map(Carrier.Part::name).toList(),
            projectType).map(name -> "; " + name.said()).orElse("")));
  }
}
