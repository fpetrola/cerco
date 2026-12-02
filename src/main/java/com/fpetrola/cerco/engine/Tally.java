package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Settled;
import java.util.List;

/** The running totals of a run across rules. */
final class Tally {
  private Settled total = Settled.NOTHING;

  void add(Settled settled) {
    total = total.plus(settled);
  }

  List<Finding> fresh() {
    return total.fresh().stream().sorted().toList();
  }

  /** What awaits a person's signature, in the order the rules found it. */
  List<Finding> unsigned() {
    return total.unsigned();
  }

  int solved() {
    return total.solved();
  }

  int frozen() {
    return total.frozen();
  }
}
