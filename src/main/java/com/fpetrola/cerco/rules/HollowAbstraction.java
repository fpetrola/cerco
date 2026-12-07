package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.Project;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * An interface of the project that two or more types implement and that offers them nothing to do: no operation at
 * all, or only accessors (`isPaid()`, `getTotal()`). Whoever holds one asks it and decides, so the abstraction keeps
 * the variation without the behaviour: the counterweight to the rules that ask for a model, so that an empty type is
 * no way to answer them. An interface of one implementation, or sealed to one, is never one (the grammar's U1); an
 * abstract class with nothing abstract is no finding either. Candidate of the second step of the grammar.
 */
public final class HollowAbstraction extends TypeLineRule {
  private static final int IMPLEMENTATIONS = 2;

  private static final Hypothesis MARKER = new Hypothesis(MissingModel.HIERARCHY_WITHOUT_IS_A,
      "the interface offers nothing", "give it the operation its holders decide on, or let it go");
  private static final Hypothesis ACCESSORS = new Hypothesis(MissingModel.BEHAVIOUR_NOT_ON_OWNER,
      "the interface offers only accessors",
      "move into the interface the operation its holders decide with those accessors, one body per implementation");

  private static final RuleCard CARD = new RuleCard("hollow-abstraction",
      "an abstraction carries behaviour: its implementations differ in what they do, not in what they answer",
      "an interface of the project with " + IMPLEMENTATIONS + " or more implementations offers no operation, or "
          + "only accessors",
      "give the interface the operation that whoever holds one decides on, implemented in each type",
      new Diagnosis("a method of adornment nobody calls, or an accessor renamed to look like an operation", MARKER,
          ACCESSORS));

  public HollowAbstraction() {
    super(CARD);
  }

  @Override
  protected List<Finding> conclude(Map<String, Integer> lines, Project project) {
    return project.interfaces().stream().filter(Declared::hollow).filter(face -> face.permits().size() != 1)
        .map(face -> found(face, project.implementations(face.name()), lines)).flatMap(Optional::stream).toList();
  }

  private Optional<Finding> found(Declared face, Set<String> implementations, Map<String, Integer> lines) {
    List<String> offered = face.inherited();
    String offers = offered.isEmpty() ? "offers nothing" : "offers only accessors (" + clipped(String.join(", ",
        offered)) + ")";
    return Optional.of(implementations).filter(some -> some.size() >= IMPLEMENTATIONS)
        .map(some -> at(face, lines, "`" + face.name() + "` " + offers + " and " + some.size()
            + " types implement it: " + clipped(String.join(", ", some))).read(read(face, offered)));
  }

  private Reading read(Declared face, List<String> offered) {
    return offered.isEmpty()
        ? MARKER.because("nothing asked of a `" + face.name() + "` is answered differently by its implementations")
        : ACCESSORS.because("whoever reads " + String.join(", ", offered) + " decides what each implementation of `"
            + face.name() + "` should do");
  }
}
