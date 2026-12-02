package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.AutopsyDesk;
import com.fpetrola.cerco.autopsy.Owed;
import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.exemptions.Applied;
import com.fpetrola.cerco.exemptions.Context;
import com.fpetrola.cerco.exemptions.ExemptionsFile;
import com.fpetrola.cerco.model.Digest;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.project.Recall;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import com.fpetrola.cerco.surface.Proposal;
import com.fpetrola.cerco.surface.Seal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * One gate over one root: feeds the scope's files through every rule one at a time, reconciles with the baseline
 * (which only shrinks), lets the approved exemptions speak, and answers with an outcome.
 */
public final class Engine {
  private final Settings settings;
  private final RuleCatalog rules;
  private final BaselineStore store;
  private final ExemptionsFile exemptionsFile;
  private final Path approvalFile;
  private final String projectVersion;
  private final Clock clock;
  private final AutopsyDesk autopsies;
  private final Recall recall;
  private final Proposal proposal;
  private final Feed feed = new Feed(new Parser(), new Generated());
  private final Path root;

  public Engine(Settings settings, Path root, String projectVersion, Clock clock) {
    this.settings = settings;
    this.root = root;
    Layout layout = new Layout(root);
    this.rules = new RuleCatalog(settings, layout);
    this.store = new BaselineStore(layout.baseline());
    this.exemptionsFile = new ExemptionsFile(layout.exemptions(), rules.ids(), settings.maxExemptions());
    this.approvalFile = layout.approved();
    this.projectVersion = projectVersion;
    this.clock = clock;
    this.autopsies = new AutopsyDesk(layout, rules.ids(), store);
    this.proposal = new Proposal(layout, new Seal(layout.seal()));
    this.recall = new Recall(layout.recall());
  }

  public BaselineStore store() {
    return store;
  }

  public RuleCatalog rules() {
    return rules;
  }

  public ExemptionsFile exemptionsFile() {
    return exemptionsFile;
  }

  public Path approvalFile() {
    return approvalFile;
  }

  public AutopsyDesk autopsies() {
    return autopsies;
  }

  public Witness witness() {
    return new Witness(store, rules);
  }

  public Outcome run(Scope scope) {
    long start = System.nanoTime();
    List<Rule> active = scope.rulesOf(rules);
    List<String> notes = new ArrayList<>();
    if (store.exists()) {
      active = adopt(active, scope, notes);
    }
    Pass pass = new Pass(active);
    int parsed = fed(scope, pass, notes);
    Signed signed = new Signed(exemptionsFile, approvalFile, configDigest(), settings.isDefault());
    Tally tally = new Tally();
    List<Solved> solved = new ArrayList<>();
    Retention retention = scope.retention(signed::releases, root);
    for (Rule rule : active) {
      tally.add(pass.settle(rule, rule.ledgerIn(store), retention,
          (ruleId, keys) -> solved.add(new Solved(ruleId, keys))));
    }
    Witness witness = witness();
    List<String> problems = signed.problemsSoFar();
    List<Owed> owed = owed(scope.fixedInCode(witness, solved, pass.digests()), signed, problems);
    Applied applied = signed.applied(tally.fresh(), new Context(LocalDate.now(clock), projectVersion, 0),
        scope.unused());
    List<Finding> fresh = new ArrayList<>(applied.remaining());
    List<Finding> unsigned = tally.unsigned();
    List<Finding> awaiting = proposed(unsigned, scope, notes, problems);
    unsigned.stream().filter(finding -> !awaiting.contains(finding)).forEach(fresh::add);
    problems.addAll(applied.problems());
    notes.addAll(applied.notes());
    if (store.exists()) {
      scope.witness(witness, pass.digests());
      problems.addAll(witness.problems());
    } else {
      notes.add("no baseline is frozen yet: every finding counts as new until `mvn verify` freezes the project");
    }
    long millis = (System.nanoTime() - start) / 1_000_000;
    return new Outcome(scope.label(), parsed, fresh, applied.exempted(), tally.solved(),
        tally.frozen(), owed, notes, problems, millis, awaiting);
  }

  /**
   * Feeds the scope's files through the rules. A run over a few files starts from what the last whole run learnt
   * about the project, and a whole run leaves what it learnt for those.
   */
  private int fed(Scope scope, Pass pass, List<String> notes) {
    scope.recalled(pass, recall, notes);
    int parsed = feed.each(scope.files(), pass::visit, pass::generated);
    feed.each(scope.tests(), pass::hear);
    scope.learnt(pass, recall);
    return parsed;
  }

  /**
   * The surface the seal lacks goes into the one proposal, rewritten as the scope says. While the proposal lacks
   * something, the findings are the agent's; once it is complete they await a person's signature, and the agent may
   * stop.
   */
  private List<Finding> proposed(List<Finding> unsigned, Scope scope, List<String> notes, List<String> problems) {
    scope.propose(proposal, unsigned);
    if (unsigned.isEmpty()) {
      return List.of();
    }
    List<String> missing = proposal.missing();
    if (!missing.isEmpty()) {
      notes.addAll(missing);
      return List.of();
    }
    problems.add(".cerco/surface/pending/proposal.md is complete: a person reads it and signs with `mvn cerco:approve`, "
        + "or says no and the new members are taken back. Not yours; tell them and stop.");
    return unsigned;
  }

  /** Freezes the project as it stands: every current finding and every oversize measure become the baseline. */
  public int freeze(Scope scope) {
    List<Rule> active = rules.baselined(store);
    Pass pass = new Pass(active);
    feed.each(scope.files(), pass::visit);
    feed.each(scope.tests(), pass::hear);
    int total = active.stream().mapToInt(rule -> pass.freeze(rule, rule.ledgerIn(store))).sum();
    store.markFrozen(LocalDate.now(clock), active.stream().map(Rule::id).toList());
    witness().recordAll(pass.digests());
    return total;
  }

  /** Rules the freeze never saw: the scope says whether they are frozen now or wait for a run over everything. */
  private List<Rule> adopt(List<Rule> active, Scope scope, List<String> notes) {
    Set<String> frozen = store.frozenRules();
    List<Rule> arrived = active.stream().filter(rule -> !rule.ledgerIn(store).adopted(frozen)).toList();
    return arrived.isEmpty() ? active : scope.adopted(active, arrived, notes);
  }


  /**
   * What was fixed in this run owes an autopsy; every one already owed is checked, and filed when complete. A rule
   * a filed autopsy proposes is owed until this cerco has it, or a person declined it with a valid signature.
   */
  private List<Owed> owed(List<Solved> solved, Signed signed, List<String> problems) {
    if (!settings.autopsies() || !store.exists()) {
      return List.of();
    }
    autopsies.owe(solved, LocalDate.now(clock));
    AutopsyDesk.Settled settled = autopsies.settle();
    settled.awaiting().forEach(id -> problems.add("the autopsy .cerco/autopsies/pending/" + id + ".md says no rule could "
        + "catch its case (`none:`), and only a person accepts that: read it and sign with `mvn cerco:approve`, or "
        + "have it propose a rule"));
    List<Owed> owed = new ArrayList<>(settled.owed());
    owed.addAll(autopsies.unbuilt(rules.known(), signed.valid() ? settings.declinedRules() : List.of()));
    return owed;
  }

  public String configDigest() {
    return Digest.of(settings.fingerprint()).hex();
  }
}
