package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.model.Aftermath;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Harvest;
import com.fpetrola.cerco.model.Ledger;
import com.fpetrola.cerco.model.LedgerShelf;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.project.Recall;
import com.fpetrola.cerco.rules.Inspection;
import com.fpetrola.cerco.rules.Rule;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * One pass over the project: a run of every rule, each fed the same file in turn right after the project learnt it,
 * the digest of each file's code, and how many files were judged.
 */
final class Pass {
  private final List<Rule> rules;
  private final Map<String, Inspection> byRule = new LinkedHashMap<>();
  private final DigestSheet digests = new DigestSheet();
  private final Project project = new Project();
  private int parsed;

  Pass(List<Rule> rules) {
    this.rules = List.copyOf(rules);
    rules.forEach(rule -> byRule.put(rule.id(), rule.inspection(project)));
  }

  void visit(ParsedFile file) {
    project.learn(file);
    byRule.values().forEach(inspection -> inspection.visit(file));
    digests.keep(file);
    parsed++;
  }

  /** How many files the rules judged: every one visited, none generated nor heard. */
  int parsed() {
    return parsed;
  }

  /** A file a tool wrote: no rule judges it, and the digests say it is generated. */
  void generated(ParsedFile file) {
    digests.keepGenerated(file);
  }

  /** A test of the project: heard by every run for who uses what, and part of what the project's digest covers. */
  void hear(ParsedFile test) {
    byRule.values().forEach(inspection -> inspection.hear(test));
    digests.keep(test);
  }

  /** Every file of the project went through: the rules may take what the project does not declare as foreign. */
  void sawEveryFile() {
    project.markWhole();
  }

  /** The project this pass learnt, for what is told of it after the rules. */
  Project project() {
    return project;
  }

  /** What the project declares is kept for the runs over a few files. */
  void leaveFor(Recall recall) {
    recall.keep(project);
  }

  /** A run over a few files starts from what the last whole run learnt; answers with what went wrong, if it did. */
  Optional<String> remember(Recall recall) {
    return recall.remind(project);
  }

  DigestSheet digests() {
    return digests;
  }

  /**
   * Every rule's harvest reconciled by its ledger in the shelf with what was frozen, in the order of the rules; then
   * what the harvests left to be done once the run is judged is done.
   */
  Tally settled(LedgerShelf shelf, Retention retention) {
    Tally tally = new Tally();
    List<Aftermath> left = new ArrayList<>();
    for (Rule rule : rules) {
      Harvest harvest = harvest(rule);
      left.add(harvest.aftermath());
      tally.add(rule.ledgerIn(shelf).reconcile(harvest, retention, tally::solve));
    }
    left.forEach(Aftermath::follow);
    return tally;
  }

  /** Every rule's harvest frozen by its ledger in the shelf; answers how many entries they froze. */
  int frozen(LedgerShelf shelf) {
    return rules.stream().mapToInt(rule -> freeze(rule, rule.ledgerIn(shelf))).sum();
  }

  /** The rule's harvest frozen by its ledger; answers how many entries it froze. */
  int freeze(Rule rule, Ledger ledger) {
    return ledger.freeze(harvest(rule));
  }

  /** Each finding the rule's run made, as it sees them with no baseline. */
  void tell(Rule rule, Consumer<Finding> told) {
    harvest(rule).findings().forEach(told);
  }

  /**
   * What the rule's run produced, after every file went through. It is made once: freezing, settling and telling a
   * rule read the same harvest, and what it left to be done is done once.
   */
  private Harvest harvest(Rule rule) {
    Harvest harvest = byRule.get(rule.id()).harvest();
    byRule.put(rule.id(), new Made(harvest));
    return harvest;
  }

  /** A run whose harvest was made: asked again, it answers the same one; no file comes after it. */
  private record Made(Harvest harvest) implements Inspection {

    @Override
    public void visit(ParsedFile file) {
    }
  }
}
