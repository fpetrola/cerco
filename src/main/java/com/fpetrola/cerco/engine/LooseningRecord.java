package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.BaselineStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The frozen findings that left the baseline while their code stayed the same, or because their file is now
 * generated: a rule or a marking changed, not the code. A rule and a key per line, apart by a tab, beside the
 * baseline; only a person accepts them, which empties it.
 */
final class LooseningRecord {
  private static final String LOOSENED = "loosened";
  private final BaselineStore store;

  LooseningRecord(BaselineStore store) {
    this.store = store;
  }

  /** Adds these keys, after those already recorded. */
  void add(List<Solved> loosened) {
    List<String> lines = new ArrayList<>(store.lines(LOOSENED));
    loosened.forEach(one -> one.keys().forEach(key -> lines.add(one.ruleId() + "\t" + key)));
    store.writeLines(LOOSENED, lines);
  }

  /** What a person has to review, when anything was loosened. */
  Optional<String> problem() {
    List<String> loosened = store.lines(LOOSENED);
    return loosened.isEmpty() ? Optional.empty() : Optional.of(loosened.size() + " frozen finding(s) left the "
        + "baseline while their code stayed the same, or because their file is now generated, so a rule or a marking "
        + "changed, not the code (.cerco/sealed/baseline/" + LOOSENED + ", the first: " + loosened.get(0) + "). A "
        + "person reviews that change of cerco and accepts it with `mvn cerco:approve`");
  }

  /** A person accepted what was loosened. */
  void clear() {
    store.writeLines(LOOSENED, List.of());
  }
}
