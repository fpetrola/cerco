package com.fpetrola.cerco.model;

import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * How the baseline keeps one rule: how its harvest is frozen, reconciled with what was frozen, and counted. Each kind
 * of rule has its own: findings counted by key, ceilings over measures, or nothing at all for a rule whose way out is
 * a person's signature.
 */
public interface Ledger {

  /** Freezes the harvest as the project stands; answers how many entries it froze. */
  int freeze(Harvest harvest);

  /**
   * The harvest against what was frozen, keeping of the baseline what the retention says stays. The keys that left
   * the baseline because their finding went away are told to {@code solved}, with the rule they belonged to.
   */
  Settled reconcile(Harvest harvest, Retention retention, BiConsumer<String, List<String>> solved);

  /** How many entries of the rule the baseline holds. */
  int frozenCount();

  /** Whether the baseline keeps anything of the rule: what a freeze runs, and what it marks as frozen. */
  boolean keeps();

  /** Whether a freeze that covered these rules covers this one too: a rule with no baseline of its own always is. */
  boolean adopted(Set<String> frozenRules);
}
