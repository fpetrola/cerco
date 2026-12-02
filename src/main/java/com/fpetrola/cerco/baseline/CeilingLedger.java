package com.fpetrola.cerco.baseline;

import com.fpetrola.cerco.model.Harvest;
import com.fpetrola.cerco.model.Ledger;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.model.Settled;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * The baseline of a rule that measures sizes: a ceiling per thing it froze over the default ceiling, which only ever
 * comes down. Its file is {@code <rule>.ceilings}, a ceiling, a tab and the key per row.
 */
public final class CeilingLedger implements Ledger {
  private final BaselineStore store;
  private final String rule;
  private final CeilingReconciler reconciler;

  CeilingLedger(BaselineStore store, String rule, int ceiling) {
    this.store = store;
    this.rule = rule;
    this.reconciler = new CeilingReconciler(rule, ceiling);
  }

  @Override
  public int freeze(Harvest harvest) {
    Map<String, Integer> frozen = reconciler.freeze(harvest.measures());
    write(frozen);
    return frozen.size();
  }

  /**
   * A ceiling whose file left a whole run is solved, unless the measure of the same code elsewhere carried it: then
   * it moved, and nothing was fixed.
   */
  @Override
  public Settled reconcile(Harvest harvest, Retention retention, BiConsumer<String, List<String>> solved) {
    if (store.enlists(rule)) {
      freeze(harvest);
    }
    Map<String, Integer> stored = frozen();
    Map<String, Integer> baseline = where(stored, key -> retention.entry(rule, key));
    CeilingReconciler.Outcome reconciled = reconciler.reconcile(harvest.measures(), baseline, retention.inScope(),
        where(stored, retention::departed));
    int gone = (int) stored.keySet().stream()
        .filter(key -> retention.gone(key) && !reconciled.carried().contains(key)).count();
    CeilingReconciler.Outcome outcome = reconciled.plusSolved(gone);
    if (store.exists() && !outcome.updated().equals(stored)) {
      write(outcome.updated());
      solved.accept(rule, stored.keySet().stream().filter(key -> baseline.containsKey(key)
          && !outcome.updated().containsKey(key) && !outcome.carried().contains(key)).toList());
    }
    return outcome.settled();
  }

  @Override
  public int frozenCount() {
    return frozen().size();
  }

  @Override
  public boolean keeps() {
    return true;
  }

  @Override
  public boolean adopted(Set<String> frozenRules) {
    return frozenRules.contains(rule);
  }

  /** The ceilings of the rule the baseline holds, by key. */
  public Map<String, Integer> frozen() {
    Map<String, Integer> ceilings = new TreeMap<>();
    store.eachRow(file(), ceilings::put);
    return ceilings;
  }

  /** Writes the rule's file; with no ceiling frozen, removes it. */
  public void write(Map<String, Integer> ceilings) {
    store.writeRows(file(), rule + ": ceiling, key", ceilings);
  }

  private String file() {
    return rule + ".ceilings";
  }

  private Map<String, Integer> where(Map<String, Integer> ceilings, Predicate<String> keep) {
    Map<String, Integer> kept = new TreeMap<>(ceilings);
    kept.keySet().removeIf(keep.negate());
    return kept;
  }
}
