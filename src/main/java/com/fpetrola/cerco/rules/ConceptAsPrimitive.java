package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.model.Where;
import com.fpetrola.cerco.project.ConceptWord;
import com.fpetrola.cerco.project.Fitting;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A `String`, `int` or `long` of one same name in four or more non-private signatures of three or more types: the
 * name is a concept of the domain that travels as a primitive, and what is done on it is done outside a type. One
 * finding per signature that carries it (an override counts once, where it is declared); names too general to stand
 * for a concept (ConceptName) are left out. Candidate of the second step of the grammar.
 */
public final class ConceptAsPrimitive extends RepeatedRule<ConceptAsPrimitive.Carried> {
  private static final int SIGNATURES = 4;
  private static final int TYPES = 3;
  private static final Set<String> PRIMITIVES = Set.of("String", "int", "long");
  private static final Set<BinaryExpr.Operator> LOGICAL = Set.of(BinaryExpr.Operator.AND, BinaryExpr.Operator.OR);

  /** A signature that carries a concept: where, in which type, the concept, and the operations done on it there. */
  public record Carried(Where where, String type, String concept, String name, Done done) implements Place {
  }

  private static final Hypothesis EXISTS = new Hypothesis(MissingModel.VALUE_WITHOUT_A_TYPE,
      "the project already declares a type named after the concept",
      "take that type in each signature instead of the primitive, and move onto it what is done on the primitive");
  private static final Hypothesis NEW = new Hypothesis(MissingModel.VALUE_WITHOUT_A_TYPE,
      "no type of the project is named after the concept",
      "Introduce Value Object: a type for the concept, with the operations done on it, taken in each signature");

  private static final RuleCard CARD = new RuleCard("concept-as-primitive",
      "a concept of the domain has a type: it does not travel as a primitive",
      "a String, int or long of one same name travels in " + SIGNATURES + " or more non-private signatures of "
          + TYPES + " or more types",
      "give the concept a type, with what is done on it, and take it in the signatures",
      new Diagnosis("a type that only keeps the primitive and hands it back, the type created while the "
          + "primitive is still passed, or the parameter renamed", EXISTS, NEW));

  public ConceptAsPrimitive() {
    super(CARD, SIGNATURES);
  }

  @Override
  protected void gather(ParsedFile file, CompilationUnit unit, List<Carried> places) {
    for (CallableDeclaration<?> callable : unit.findAll(CallableDeclaration.class, this::counted)) {
      callable.getParameters().stream().filter(parameter -> PRIMITIVES.contains(parameter.getType().asString()))
          .filter(parameter -> !new ConceptName(parameter.getNameAsString()).generic())
          .forEach(parameter -> places.add(carried(file, callable, parameter)));
    }
  }

  /** A signature counts when it is not private and does not override: an override is counted where it is declared. */
  private boolean counted(CallableDeclaration<?> callable) {
    return !callable.isPrivate() && callable.getAnnotationByName("Override").isEmpty();
  }

  private Carried carried(ParsedFile file, CallableDeclaration<?> callable, Parameter parameter) {
    Spot spot = new Spot(parameter);
    String name = parameter.getNameAsString();
    String type = parameter.getType().asString();
    Done done = callable.findAll(BinaryExpr.class, operation -> !LOGICAL.contains(operation.getOperator()))
        .stream().filter(operation -> Stream.of(operation.getLeft(), operation.getRight()).anyMatch(side -> named(side,
            name))).map(operation -> Done.of(operation.getOperator(), type)).reduce(new Done(0, 0, 0), Done::plus);
    return new Carried(new Where(file.name(), spot.line(), spot.member()), callable.findAncestor(TypeDeclaration.class)
        .map(owner -> new DeclaredType(owner).name()).orElse(""), type + " " + name, name, done);
  }

  private static boolean named(Expression side, String name) {
    return side.toNameExpr().filter(bare -> bare.getNameAsString().equals(name)).isPresent();
  }

  /** A part of a type the project declares, named by a suffix (`ruleId`), is primitive-where-type-exists's. */
  @Override
  protected boolean counts(Carried place, Project project) {
    return !new ConceptWord(place.name()).suffixed() || new Fitting(project).named(place.name()).isEmpty();
  }

  @Override
  protected String what(Carried place, Project project) {
    return place.concept();
  }

  @Override
  protected boolean enough(Shared<Carried> shared) {
    return shared.places().stream().map(Carried::type).collect(Collectors.toSet()).size() >= TYPES;
  }

  @Override
  protected Finding found(Carried place, Shared<Carried> shared, Project project) {
    int types = shared.places().stream().map(Carried::type).collect(Collectors.toSet()).size();
    Done done = shared.places().stream().map(Carried::done).reduce(new Done(0, 0, 0), Done::plus);
    String first = new FirstThree(shared.places().stream().map(Place::member).distinct().sorted().toList()).said();
    String detail = "`" + place.concept() + "` in " + place.member() + ": it travels in " + shared.members()
        + " signatures of " + types + " types (" + first + "), and " + done.said();
    return finding(place, detail, place.concept()).read(read(place, shared, project));
  }

  /** The type the project already names after the concept, or a new one with the concept's name. */
  private Reading read(Carried place, Shared<Carried> shared, Project project) {
    String travels = "`" + place.concept() + "` travels in " + shared.members() + " signatures; ";
    return new Fitting(project).named(place.name()).stream().findFirst()
        .map(type -> EXISTS.because(travels + new Suggestion(type).text() + " already exists: take it there"))
        .orElseGet(() -> NEW.because(travels + SuggestedName.concept(place.name()).said()));
  }
}
