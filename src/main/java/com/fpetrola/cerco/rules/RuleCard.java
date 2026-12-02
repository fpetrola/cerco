package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import java.util.Set;
import java.util.stream.Stream;

/**
 * What a rule says of itself: its id, the principle it protects, what it catches, what to do about it, the models its
 * smell usually hides, and the rule ids an autopsy asked for that it answers too. A value: the rule is its behaviour.
 */
public record RuleCard(String id, String principle, String description, String remedy, Diagnosis diagnosis,
    Set<String> alsoAnswers) {

  public RuleCard {
    alsoAnswers = Set.copyOf(alsoAnswers);
  }

  /** A rule about honesty rather than design: it suspects no model. */
  public RuleCard(String id, String principle, String description, String remedy) {
    this(id, principle, description, remedy, new Diagnosis(""));
  }

  public RuleCard(String id, String principle, String description, String remedy, Diagnosis diagnosis) {
    this(id, principle, description, remedy, diagnosis, Set.of());
  }

  /** The same card, suspecting what a family of rules suspects for all its members. */
  public RuleCard diagnosed(Diagnosis suspected) {
    return new RuleCard(id, principle, description, remedy, suspected, alsoAnswers);
  }

  /** The ids an autopsy's debt is paid by: this rule's own, and the needs that turned out to be part of it. */
  public Stream<String> answers() {
    return Stream.concat(Stream.of(id), alsoAnswers.stream());
  }

  /** The rule as `cerco:explain` lists it, with how much of it the baseline froze. */
  public String explained(int frozen) {
    return "\n" + id + "  (frozen: " + frozen + ")\n"
        + "  principle: " + principle + "\n"
        + "  what: " + description + "\n"
        + "  do: " + remedy + "\n"
        + diagnosis.suspects("  may hide ");
  }

  /** What the report says above the new findings of the rule: what it protects and what to do. */
  public String told() {
    return "  principle: " + principle + "\n  do: " + remedy + "\n";
  }

  /** A finding nobody read yet, of a rule that suspects one model only, reads as that model. */
  public Finding settle(Finding finding) {
    return diagnosis.settle(finding);
  }
}
