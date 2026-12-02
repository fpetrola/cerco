package com.fpetrola.cerco.model;

import java.util.List;

/**
 * What one run of one rule produced. Its findings are what the rule says with no baseline; how it is settled against
 * the baseline, or frozen into it, is up to the bookkeeper of its kind: each harvest names its own.
 */
public interface Harvest {

  /** The findings as the rule sees them with no baseline: for a budget rule, what goes over the default ceiling. */
  List<Finding> findings();

  /** This harvest reconciled with the baseline, by the bookkeeping of its kind. */
  Settled settleWith(Bookkeeper keeper);

  /** This harvest frozen into the baseline, by the bookkeeping of its kind; answers how many entries it froze. */
  int freezeWith(Bookkeeper keeper);
}
