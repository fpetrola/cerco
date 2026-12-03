package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.BaselineStore;
import java.util.List;

/**
 * The witness's side of a run: of what was solved, what was fixed in the code, and, once a baseline exists, what was
 * read kept as witness and what only a person can settle told as problems. With no baseline, a note says why every
 * finding counts as new.
 */
final class Witnessing {
  private final Witness witness;
  private final BaselineStore store;

  Witnessing(Witness witness, BaselineStore store) {
    this.witness = witness;
    this.store = store;
  }

  /** The solved keys whose code changed, as the scope lets the witness tell them. */
  List<Solved> fixed(Scope scope, List<Solved> solved, DigestSheet sheet) {
    return scope.fixedInCode(witness, solved, sheet);
  }

  /** Keeps what the run read and tells what only a person can settle; with no baseline, notes that. */
  void witnessed(Scope scope, DigestSheet sheet, RunLog log) {
    if (store.exists()) {
      scope.witness(witness, sheet);
      log.waitEach("baseline change", witness.problems());
    } else {
      log.note("no baseline is frozen yet: every finding counts as new until `mvn verify` freezes the project");
    }
  }
}
