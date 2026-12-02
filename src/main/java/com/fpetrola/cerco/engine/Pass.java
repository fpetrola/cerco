package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Harvest;
import com.fpetrola.cerco.model.Ledger;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.model.Settled;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.project.Recall;
import com.fpetrola.cerco.rules.Inspection;
import com.fpetrola.cerco.rules.Rule;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * One pass over the project: a run of every rule, each fed the same file in turn right after the project learnt it,
 * and the digest of each file's code.
 */
final class Pass {
  private final Map<String, Inspection> byRule = new LinkedHashMap<>();
  private final Digests digests = new Digests();
  private final Project project = new Project();

  Pass(List<Rule> rules) {
    rules.forEach(rule -> byRule.put(rule.id(), rule.inspection(project)));
  }

  void visit(ParsedFile file) {
    project.learn(file);
    byRule.values().forEach(inspection -> inspection.visit(file));
    digests.keep(file);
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

  /** What the project declares is kept for the runs over a few files. */
  void leaveFor(Recall recall) {
    recall.keep(project);
  }

  /** A run over a few files starts from what the last whole run learnt; answers with what went wrong, if it did. */
  Optional<String> remember(Recall recall) {
    return recall.remind(project);
  }

  Digests digests() {
    return digests;
  }

  /** The rule's harvest reconciled by its ledger with what was frozen. */
  Settled settle(Rule rule, Ledger ledger, Retention retention, BiConsumer<String, List<String>> solved) {
    return ledger.reconcile(harvest(rule), retention, solved);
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
   * What the rule's run produced, after every file went through. It is made once: a rule may tell something when it
   * makes it (the sealed surface tells its upkeep what a whole run offered), and a second making would tell it twice.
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
