package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Settled;
import java.util.ArrayList;
import java.util.List;

/** The running totals of a run across rules, and the keys each rule solved. */
final class Tally {
  private Settled total = Settled.NOTHING;
  private final List<Solved> solvedKeys = new ArrayList<>();

  void add(Settled settled) {
    total = total.plus(settled);
  }

  /** A rule's frozen keys its run no longer found. */
  void solve(String ruleId, List<String> keys) {
    solvedKeys.add(new Solved(ruleId, keys));
  }

  /** The keys solved, rule by rule in the order the rules were settled. */
  List<Solved> solvedKeys() {
    return List.copyOf(solvedKeys);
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
