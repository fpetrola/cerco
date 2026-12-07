package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Where;
import com.fpetrola.cerco.project.ConceptWord;
import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.Fitting;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.type.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Parts of a type the project already declares, passed or kept loose: adjacent parameters of a method whose names and
 * types are two or more parts of a type of the project (Preserve Whole Object), or a primitive named after a type of
 * the project by a suffix (`String ruleId` with `Rule`) in two or more places, parameters or fields. Fields are not
 * the parts of another type: two types that keep the same collaborators are siblings. Constructors, factories, a
 * method that builds the type (answers it or makes it with {@code new}) and the members of the type itself, or of a
 * type nested in it, are left out, and so is a name of a library type the file imports. When the type exists this
 * rule, not concept-as-primitive, reports the concept. Candidate of the second step of the grammar.
 */
public final class PrimitiveWhereTypeExists extends PlacesRule<Loose> {
  private static final int PLACES = 2;
  /** How many fields of the type a run may leave out and still be its parts (calibration F4, variant v2). */
  private static final int LEFT_OUT = 1;

  private static final Hypothesis WHOLE = new Hypothesis(MissingModel.CONCEPT_WITHOUT_A_CLASS,
      "adjacent parts are the parts of a type the project declares",
      "Preserve Whole Object: receive the type instead of its parts");
  private static final Hypothesis NAMED = new Hypothesis(MissingModel.VALUE_WITHOUT_A_TYPE,
      "a primitive is named after a type the project declares",
      "take the type instead of the primitive that stands for it");

  private static final RuleCard CARD = new RuleCard("primitive-where-type-exists",
      "a type that exists is used: its parts do not travel loose",
      "adjacent parameters are parts of a type of the project, or a primitive named after one travels in "
          + PLACES + " or more places",
      "receive or take the type that already exists",
      new Diagnosis("the type built and taken apart on the next line", WHOLE, NAMED));

  /** A part of a place named after a type of the project. */
  private record Named(Loose place, Carrier.Part part) {
  }

  public PrimitiveWhereTypeExists() {
    super(CARD);
  }

  @Override
  protected void gather(ParsedFile file, CompilationUnit unit, List<Loose> places) {
    unit.findAll(MethodDeclaration.class, method -> !factory(method) && method.getParameters().isNonEmpty())
        .forEach(method -> loose(where(file, method.getParameter(0), new Spot(method.getParameter(0)).member()),
            method.getParameter(0), builds(method), method.getParameters().stream().map(parameter ->
                new Carrier.Part(parameter.getType().asString(), parameter.getNameAsString())).toList())
            .ifPresent(places::add));
    unit.findAll(TypeDeclaration.class).forEach(type -> loose(where(file, type, new DeclaredType(type).name()), type,
        Set.of(), fields(type)).ifPresent(places::add));
  }

  private String simple(ImportDeclaration declared) {
    return declared.getName().getIdentifier();
  }

  /** A static method that answers its own type is a factory: it is where the parts become the whole. */
  private boolean factory(MethodDeclaration method) {
    return method.isStatic() && method.findAncestor(TypeDeclaration.class)
        .filter(type -> type.getNameAsString().equals(method.getType().asString())).isPresent();
  }

  /** The types a method builds, by simple name: the one it answers and those it makes with {@code new}. */
  private Set<String> builds(MethodDeclaration method) {
    return Stream.concat(Stream.of(method.getType()).filter(Type::isClassOrInterfaceType)
        .map(type -> type.asClassOrInterfaceType().getNameAsString()), method.findAll(ObjectCreationExpr.class)
        .stream().map(made -> made.getType().getNameAsString())).collect(Collectors.toSet());
  }

  private List<Carrier.Part> fields(TypeDeclaration<?> type) {
    return type.getFields().stream().filter(field -> !field.isStatic()).flatMap(this::parts).toList();
  }

  private Stream<Carrier.Part> parts(FieldDeclaration field) {
    return field.getVariables().stream().map(VariableDeclarator::getNameAsString)
        .map(name -> new Carrier.Part(field.getElementType().asString(), name));
  }

  private Optional<Loose> loose(Where where, Node at, Set<String> builds, List<Carrier.Part> parts) {
    return Optional.of(parts).filter(some -> !some.isEmpty()).map(some -> new Loose(where, owners(at), builds, some,
        imports(at)));
  }

  /** What the file of a node imports by simple name, one type at a time. */
  private Map<String, String> imports(Node at) {
    return at.findCompilationUnit().stream().flatMap(unit -> unit.getImports().stream())
        .filter(one -> !one.isAsterisk() && !one.isStatic())
        .collect(Collectors.toMap(this::simple, ImportDeclaration::getNameAsString, (one, two) -> one));
  }

  /** The types a node sits in, and the node itself when it is one. */
  private List<String> owners(Node at) {
    return at.findCompilationUnit().stream().flatMap(unit -> unit.findAll(TypeDeclaration.class,
        type -> type.equals(at) || type.isAncestorOf(at)).stream()).map(type -> new DeclaredType(type).name()).toList();
  }

  @Override
  protected List<Finding> conclude(List<Loose> places, Project project) {
    Fitting fitting = new Fitting(project);
    List<Finding> findings = new ArrayList<>();
    places.forEach(place -> whole(place, fitting, project).ifPresent(findings::add));
    Map<Declared, List<Named>> named = new LinkedHashMap<>();
    places.forEach(place -> place.parts().forEach(part -> standsFor(part, place, fitting)
        .ifPresent(type -> named.computeIfAbsent(type, k -> new ArrayList<>()).add(new Named(place, part)))));
    named.forEach((type, carrying) -> findings.addAll(carried(type, carrying)));
    return findings;
  }

  /**
   * The longest run of a method's parameters that are, by name and type, two or more parts of one type of the
   * project, all of its fields or all but one; when the longest run held by a type leaves out more, there is no
   * finding, not a shorter run of another type. Fields are not: two types that keep the same collaborators are
   * siblings, not each other's parts. Nor is a method that builds a type holding a run of them: there the parts
   * become the whole.
   */
  private Optional<Finding> whole(Loose place, Fitting fitting, Project project) {
    List<List<Carrier.Part>> runs = Optional.of(place).filter(one -> !one.kept()).stream()
        .flatMap(one -> one.runs().stream())
        .filter(run -> run.stream().allMatch(part -> project.declaresField(part.name())))
        .filter(run -> !run.stream().allMatch(part -> new ConceptName(part.name()).generic())).toList();
    if (runs.stream().anyMatch(run -> holders(run, fitting).anyMatch(place::builds))) {
      return Optional.empty();
    }
    return runs.stream().flatMap(run -> holders(run, fitting).filter(place::mayTake).limit(1)
        .map(type -> Optional.of(type).filter(one -> run.size() >= one.fields().size() - LEFT_OUT)
            .map(one -> found(place, run, one)))).findFirst().flatMap(finding -> finding);
  }

  /** The types of the project that hold the run, each part by name and type. */
  private Stream<Declared> holders(List<Carrier.Part> run, Fitting fitting) {
    return fitting.holding(run.stream().map(Carrier.Part::name).collect(Collectors.toSet())).stream()
        .filter(type -> holdsAlike(type, run));
  }

  private boolean holdsAlike(Declared type, List<Carrier.Part> run) {
    return run.stream().allMatch(part -> type.field(part.name()).filter(part.type()::equals).isPresent());
  }

  private Finding found(Loose place, List<Carrier.Part> run, Declared type) {
    String parts = run.stream().map(part -> part.type() + " " + part.name()).collect(Collectors.joining(", "));
    return place.finding(id(), "`" + parts + "` in " + place.member() + " are the parts of `" + type.name() + "`",
        type.qualified()).read(WHOLE.because(new Suggestion(type).text() + " already holds them: receive the whole"));
  }

  /**
   * The type of the project a primitive part names by a suffix (`ruleId`, `gameName`), when the place may take it. A
   * bare word (`String rule`, `int row`) is concept-as-primitive's, whose reading names the type when it exists.
   */
  private Optional<Declared> standsFor(Carrier.Part part, Loose place, Fitting fitting) {
    return Optional.of(part).filter(Carrier.Part::primitive)
        .filter(one -> new ConceptWord(one.name()).suffixed()).flatMap(one -> fitting.named(one.name()).stream()
            .filter(place::mayTake).findFirst());
  }

  private List<Finding> carried(Declared type, List<Named> carrying) {
    long places = carrying.stream().map(Named::place).map(Place::member).distinct().count();
    return carrying.stream().filter(named -> places >= PLACES).map(named -> named.place().finding(id(), "`"
        + named.part().type() + " " + named.part().name() + "` in " + named.place().member() + " names `"
        + type.name() + "`, which exists; " + places + " places carry it", type.qualified(), named.part().name())
        .read(NAMED.because("`" + type.name() + "` already exists: take it instead of the primitive"))).toList();
  }
}
