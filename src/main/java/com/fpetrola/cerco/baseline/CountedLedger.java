package com.fpetrola.cerco.baseline;

import com.fpetrola.cerco.model.Harvest;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Ledger;
import com.fpetrola.cerco.model.Narrowing;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.model.Settled;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * The baseline of a rule that counts its findings by key: three identical violations frozen are three. Its file is
 * {@code <rule>.txt}, a count, a tab and the key per row.
 */
public final class CountedLedger implements Ledger {
  private final BaselineStore store;
  private final String rule;
  private final Narrowing narrowing;

  CountedLedger(BaselineStore store, String rule, Narrowing narrowing) {
    this.store = store;
    this.rule = rule;
    this.narrowing = narrowing;
  }

  @Override
  public int freeze(Harvest harvest) {
    Multiset frozen = Multiset.of(harvest.findings().stream().map(finding -> finding.key().text()).toList());
    write(frozen);
    return frozen.total();
  }

  @Override
  public Settled reconcile(Harvest harvest, Retention retention, BiConsumer<String, List<String>> solved) {
    if (store.enlists(rule)) {
      freeze(harvest);
    }
    Multiset stored = frozen();
    Multiset baseline = stored.where(key -> retention.entry(rule, key));
    Reconciliation reconciliation = new Reconciler().reconcile(baseline, retention.inScope(), harvest.findings(),
        stored.where(retention::departed), narrowing);
    if (store.exists() && !reconciliation.updated().sameAs(stored)) {
      write(reconciliation.updated());
      solved.accept(rule, reconciliation.solvedAmong(baseline));
    }
    return reconciliation.settled();
  }

  @Override
  public int frozenCount() {
    return frozen().total();
  }

  @Override
  public boolean keeps() {
    return true;
  }

  @Override
  public boolean adopted(Set<String> frozenRules) {
    return frozenRules.contains(rule);
  }

  /** Whether the baseline holds a finding of the rule in any of these files. */
  public boolean holdsAnyIn(Set<String> files) {
    return frozen().where(key -> files.contains(Key.parse(key).file())).total() > 0;
  }

  /** The findings of the rule the baseline holds, each key with how many times. */
  public Multiset frozen() {
    Multiset set = new Multiset();
    store.eachRow(file(), set::add);
    return set;
  }

  /** Writes the rule's file; with nothing frozen, removes it. */
  public void write(Multiset set) {
    store.writeRows(file(), rule + ": count, key", set.view());
  }

  private String file() {
    return rule + ".txt";
  }
}
