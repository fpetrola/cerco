package com.fpetrola.cerco.rules;

import java.util.List;
import java.util.stream.Stream;

/**
 * Rules being measured before they gate anything: `mvn cerco:survey` runs them over the reactor, and they join the
 * catalogue only after their record (doc/reglas) shows they find real cases beyond the one that gave them birth.
 */
public final class CandidateCatalog {

  /** Every candidate, freshly built, in the order the survey lists them. */
  public List<Rule> all() {
    return List.of(new ConstantArgument(), new StaticFilledByInstance(), new UnusedMember(),
        new HierarchyAskedFromOutside(), new SetFromOutside(),
        new UnpackedAtTheCall(), new SaidInTwoCalls(), new OneAndMany(), new ToldOneByOne(),
        new OverriddenToNothing(), new RefusedInTheRoot(), new OptionalAsked(), new OptionalToNull(),
        new SentinelReturned(), new MethodIgnoresItsObject(), new StateWithoutBehaviour(), new MiddleMan(), new DispatchByKey(), new WalkedByTheVisitor(),
        new MethodStatements(), new MethodParameters(), new MethodDecisions(), new MethodNesting(), new TypeFields(),
        new TypeMethods());
  }

  /** The candidates to measure along the active rules: those named, every one when `all` is named. */
  List<Rule> named(List<String> named) {
    return all().stream().filter(rule -> named.contains(rule.id()) || named.contains("all")).toList();
  }

  /** The rule ids the candidates answer: a rule an autopsy asked for is owed no more once it is a candidate. */
  Stream<String> answers() {
    return all().stream().map(Rule::card).flatMap(RuleCard::answers);
  }
}
