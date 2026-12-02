package com.fpetrola.cerco.model;

import java.util.List;

/**
 * What one run of one rule produced. Its findings are what the rule says with no baseline; how it is settled against
 * the baseline, or frozen into it, is up to the rule's ledger, which reads of it what its kind keeps.
 */
public interface Harvest {

  /** The findings as the rule sees them with no baseline: for a budget rule, what goes over the default ceiling. */
  List<Finding> findings();

  /** The sizes the rule measured, every one of them: none for a rule that only finds. */
  List<Measure> measures();

  /** What the run leaves to be done once it is judged: nothing, but for a rule that keeps something beside it. */
  default Aftermath aftermath() {
    return Aftermath.NONE;
  }
}
