package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.rules.Rule;
import java.util.List;
import java.util.Set;

/**
 * The rules a run judges, once a baseline exists: those the freeze never saw arrived since, and the scope says whether
 * they are frozen now (a run over the whole project) or wait for such a run (a run over a part), and tells the log.
 */
final class Adoption {
  private final BaselineStore store;

  Adoption(BaselineStore store) {
    this.store = store;
  }

  /** Of the scope's active rules, those this run judges. */
  List<Rule> judged(List<Rule> active, Scope scope, RunLog log) {
    if (!store.exists()) {
      return active;
    }
    Set<String> frozen = store.frozenRules();
    List<Rule> arrived = active.stream().filter(rule -> !rule.ledgerIn(store).adopted(frozen)).toList();
    return arrived.isEmpty() ? active : scope.adopted(active, arrived, log);
  }
}
