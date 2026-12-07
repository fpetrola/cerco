package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.type.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * state-asked-across-methods followed through the forms that hide the field (second step of the grammar, F5): a field
 * its own class asks about in three or more methods, counting a yes-or-no query of it, a query of it against a named
 * constant, `equals` against a constant, `this.x` beside a local `x`, and a query of the class that only tests it
 * (see {@link QuestionReader}); different questions about one field add up. A field the plain forms already ask in
 * three methods is the active rule's, not this one's. When the field is already of a family of the project, the
 * reading names that family instead of a new type (calibration F9). Candidate, measured apart from the active rule.
 */
public final class StateAskedThroughQueries extends SiteRule<StateAskedThroughQueries.Asked> {
  private static final int METHODS = 3;
  private static final Hypothesis STATE = new Hypothesis(MissingModel.STATE_WITHOUT_AN_OBJECT,
      "the field changes while the object lives, and methods behave by it",
      "a state object per value, which the methods delegate to and which knows what comes next");
  private static final Hypothesis KIND = new Hypothesis(MissingModel.VARIATION_AS_DATA,
      "the field is fixed when the object is built, and methods behave by it",
      "a subclass or a strategy per value, chosen once where the object is made");

  private static final RuleCard CARD = new RuleCard("state-asked-through-queries",
      "an object that behaves in several ways is several objects: none of them asks which one it is",
      "a field is asked about, through a query of it or of its class or with equals, in " + METHODS + " or more "
          + "methods of its own class: the class is several behaviours in one, and each method asks which is on",
      "when the field changes, a state object per value the methods delegate to; when it is fixed at "
          + "construction, a subclass or a strategy per value",
      new Diagnosis("an enum in place of the boolean with the same tests, a query like isPaid() that hides the same "
          + "test, a state type that only answers isX(), a map from each value to a lambda, or the tests gathered "
          + "in one private method every other calls", STATE, KIND));

  /** A field asked about: its finding as the file reads it, the field's declared type, and the reading's opening. */
  record Asked(Finding finding, String fieldType, String opening) {
  }

  public StateAskedThroughQueries() {
    super(CARD);
  }

  @Override
  protected Finding found(Asked site) {
    return site.finding();
  }

  /** The file's reading, unless the field's type is a family of the project: then that family is the model. */
  @Override
  protected Function<Asked, Optional<Reading>> reader(List<Asked> sites, Project project) {
    return site -> project.declared(site.fieldType()).filter(type -> type.isAbstract() && made(type, project) >= 2)
        .flatMap(type -> site.finding().reading().map(said -> new Reading(said.model(), site.opening() + "; "
            + new Suggestion(type).text() + " is already a family of the project (" + made(type, project)
            + " subtypes): its members can take what the tests decide", said.then())));
  }

  /**
   * How many classes of the project implement or extend the type, at any depth, sub-interfaces left out. The
   * project knows types by simple name: two homonyms in different packages share their subtypes.
   */
  private static int made(Declared type, Project project) {
    return project.implementations(type.name()).size();
  }

  @Override
  protected List<Asked> sites(ParsedFile file, CompilationUnit unit) {
    List<Asked> findings = new ArrayList<>();
    for (TypeDeclaration<?> type : unit.findAll(TypeDeclaration.class)) {
      QuestionReader questions = new QuestionReader(type);
      Map<String, Set<String>> asking = new TreeMap<>();
      Map<String, Set<String>> plainly = new TreeMap<>();
      Map<String, Set<String>> through = new TreeMap<>();
      for (MethodDeclaration method : type.getMethods()) {
        questions.asked(method).forEach(asked -> {
          String where = method.getNameAsString() + "()";
          asking.computeIfAbsent(asked.field(), k -> new TreeSet<>()).add(where);
          plainly.computeIfAbsent(asked.field(), k -> new TreeSet<>()).addAll(asked.plain() ? Set.of(where)
              : Set.of());
          asked.through().ifPresent(query -> through.computeIfAbsent(asked.field(), k -> new TreeSet<>()).add(query));
        });
      }
      asking.entrySet().stream().filter(entry -> entry.getValue().size() >= METHODS)
          .filter(entry -> plainly.get(entry.getKey()).size() < METHODS)
          .forEach(entry -> findings.add(found(file, type, entry, through)));
    }
    return findings;
  }

  private Asked found(ParsedFile file, TypeDeclaration<?> type, Map.Entry<String, Set<String>> asked,
      Map<String, Set<String>> through) {
    String field = asked.getKey();
    Set<String> methods = asked.getValue();
    String declared = type.getFieldByName(field).map(one -> one.getElementType()).filter(Type::isClassOrInterfaceType)
        .map(written -> written.asClassOrInterfaceType().getNameAsString()).orElse("");
    Optional<String> changed = changed(type, field);
    String opening = opening(field, methods.size(), changed);
    return new Asked(finding(file, type, "`" + field + "` is asked in " + methods.size() + " methods of "
        + new DeclaredType(type).name() + ": " + clipped(String.join(", ", methods))
        + Optional.ofNullable(through.get(field)).map(queries -> "; through " + String.join(", ", queries))
            .orElse(""), new DeclaredType(type).name() + "." + field)
        .read(read(type.getNameAsString(), field, opening, changed.isPresent())), declared, opening);
  }

  /** What the reading says before it names the model: whether the field changes, and in how many methods. */
  private String opening(String field, int methods, Optional<String> changed) {
    return changed.map(where -> "`" + field + "` is changed in " + where + " and tested in " + methods
        + " methods").orElseGet(() -> "`" + field + "` is never changed by a method and is tested in " + methods
        + " methods");
  }

  private Optional<String> changed(TypeDeclaration<?> type, String field) {
    return type.getMethods().stream().filter(method -> !method.findAll(AssignExpr.class,
        assignment -> named(assignment.getTarget()).filter(field::equals).isPresent()).isEmpty())
        .map(method -> method.getNameAsString() + "()").findFirst();
  }

  /** A field some method assigns is a state on the move; one only its construction sets is a kind. */
  private Reading read(String owner, String field, String opening, boolean moves) {
    return moves ? STATE.because(opening + "; " + SuggestedName.state(owner, field).said())
        : KIND.because(opening + "; " + SuggestedName.strategy(owner, field).said());
  }

  /** `field` or `this.field` as a name. */
  private Optional<String> named(Expression expression) {
    return new FieldRef(expression).anyName();
  }
}
