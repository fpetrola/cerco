package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.Operation;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.project.Visited;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * A visitor of the project that leaves visits empty by default: a subtype added to the family, or a visitor that
 * forgets one, compiles and does nothing, so the visitor no longer says every case is answered. A visitor is told by
 * its shape (Fitting's definition): an interface a member of a family takes alone, with two or more operations each
 * taking one member of that family. Measured as a candidate of the second step of the grammar in 0.38.0, adopted in
 * 0.39.0.
 */
public final class TotalVisitor extends TypeLineRule {

  private static final Hypothesis FORGOTTEN = new Hypothesis(MissingModel.DISPATCH_FROM_OUTSIDE,
      "the visits left empty are cases no visitor wrote yet",
      "declare each visit without a body, so every visitor answers every subtype; one that truly does nothing says "
          + "so in its own body");

  private static final RuleCard CARD = new RuleCard("total-visitor",
      "polymorphism: a visitor answers every member of its family",
      "a visitor of the project declares visits with an empty default body",
      "declare the visits without a body and write the empty case where a visitor means it",
      new Diagnosis("an abstract adapter with the same empty bodies, or a default that throws", FORGOTTEN));

  public TotalVisitor() {
    super(CARD);
  }

  @Override
  protected List<Finding> conclude(Map<String, Integer> lines, Project project) {
    return project.visited().stream().map(visited -> found(visited, lines)).flatMap(Optional::stream).toList();
  }

  private Optional<Finding> found(Visited visited, Map<String, Integer> lines) {
    Declared visitor = visited.visitor();
    List<Operation> empty = visited.emptyByDefault();
    String names = empty.stream().map(visit -> visit.name() + "(" + String.join(", ", visit.parameters()) + ")")
        .collect(Collectors.joining(", "));
    return Optional.of(empty).filter(some -> !some.isEmpty()).map(some -> at(visitor, lines, "`" + visitor.name()
        + "` leaves " + some.size() + " of its " + visited.visits().size() + " visits empty by default: "
        + clipped(names))
        .read(FORGOTTEN.because("a subtype added to `" + visited.family().root() + "` or a visitor that forgets one "
            + "compiles and does nothing")));
  }
}
