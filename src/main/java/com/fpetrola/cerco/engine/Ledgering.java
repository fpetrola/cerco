package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * The baseline's side of a run: what a pass found settled against what was frozen (which only shrinks), and the
 * project frozen as it stands, with the witness of what was read.
 */
final class Ledgering {
  private final RuleCatalog rules;
  private final BaselineStore store;
  private final Witness witness;
  private final Path root;
  private final Clock clock;
  private final Feed feed = new Feed(new Parser(), new Generated());

  Ledgering(RuleCatalog rules, BaselineStore store, Witness witness, Path root, Clock clock) {
    this.rules = rules;
    this.store = store;
    this.witness = witness;
    this.root = root;
    this.clock = clock;
  }

  /** The pass settled rule by rule, keeping what the scope keeps and releasing what a signed exemption covers. */
  Tally settled(Pass pass, Scope scope, Signed signed) {
    return pass.settled(store, scope.retention(signed::releases, root));
  }

  /** Freezes the project as it stands: every current finding and every oversize measure become the baseline. */
  int freeze(Scope scope) {
    List<Rule> active = rules.baselined(store);
    Pass pass = new Pass(active);
    feed.each(scope.files(), pass::visit);
    feed.each(scope.tests(), pass::hear);
    int total = pass.frozen(store);
    store.markFrozen(LocalDate.now(clock), active.stream().map(Rule::id).toList());
    witness.recordAll(pass.digests());
    return total;
  }
}
