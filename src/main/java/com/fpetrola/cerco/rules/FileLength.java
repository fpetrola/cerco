package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Reading;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Collectors;
import com.fpetrola.cerco.model.Measure;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.List;

/** How long a file is. A long file is several concepts sharing a name. */
public final class FileLength extends CardedRule implements BudgetRule {
  private final int ceiling;
  private static final Hypothesis APART = new Hypothesis(MissingModel.CONCEPT_WITHOUT_A_CLASS,
      "some fields and the methods using them go together", "extract the class each group forms");
  private static final Hypothesis ELSEWHERE = new Hypothesis(MissingModel.BEHAVIOUR_NOT_ON_OWNER,
      "many methods work on another object's data", "move them to the object they are handed");

  public FileLength(int ceiling) {
    super(said(ceiling));
    this.ceiling = ceiling;
  }

  /** What the rule says of itself, at this ceiling. */
  private static RuleCard said(int ceiling) {
    return new RuleCard("file-length",
        "cohesion: one file, one concept",
        "a file over " + ceiling + " lines holds more than one responsibility; files the baseline froze longer "
            + "may only shrink",
        "split it along the responsibilities it already has: the groups of methods that share fields are the "
            + "classes waiting to be named",
        new Diagnosis("a second file with the leftovers, named Helper or Part2", APART, ELSEWHERE));
  }

  private Measure read(ParsedFile file, Measure measure) {
    return file.unit().flatMap(unit -> unit.findAll(TypeDeclaration.class).stream()
            .max(Comparator.comparingInt(type -> type.getMembers().size())))
        .flatMap(type -> reading(type.getNameAsString(), new Cohesion(type))).map(measure::read).orElse(measure);
  }

  /** What the largest type of a long file is made of; nothing when all of it hangs together. */
  private Optional<Reading> reading(String type, Cohesion cohesion) {
    List<Cohesion.Group> groups = cohesion.groups();
    int loose = cohesion.loose().size();
    if (groups.size() >= 2) {
      return Optional.of(APART.because("`" + type + "` has " + groups.size() + " groups of methods that share no "
          + "field and never call each other: " + groups.stream().limit(3).map(Cohesion.Group::said)
              .collect(Collectors.joining("; "))));
    }
    return Optional.of(ELSEWHERE.because(loose + " of the " + cohesion.methods() + " methods of `" + type
        + "` reach none of its fields")).filter(reading -> loose >= 3 && loose * 2 >= cohesion.methods());
  }

  @Override
  public int ceiling() {
    return ceiling;
  }

  @Override
  public List<Measure> measured(ParsedFile file) {
    Measure measure = new Measure(Key.of(file.name(), "file"), file.name(), 1, file.lines(), file.lines() + " lines");
    return List.of(file.lines() > ceiling ? read(file, measure) : measure);
  }
}
