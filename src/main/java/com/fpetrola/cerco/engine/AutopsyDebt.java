package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.AutopsyDesk;
import com.fpetrola.cerco.autopsy.Owed;
import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * What was fixed in a run owes an autopsy; every one already owed is checked, and filed when complete. A rule a filed
 * autopsy proposes is owed until this cerco has it, or a person declined it with a valid signature. Nothing is owed
 * when autopsies are off or nothing is frozen.
 */
final class AutopsyDebt {
  private final Settings settings;
  private final RuleCatalog rules;
  private final BaselineStore store;
  private final AutopsyDesk autopsies;
  private final Clock clock;

  AutopsyDebt(Settings settings, RuleCatalog rules, BaselineStore store, AutopsyDesk autopsies, Clock clock) {
    this.settings = settings;
    this.rules = rules;
    this.store = store;
    this.autopsies = autopsies;
    this.clock = clock;
  }

  /** The autopsies owed after these keys were fixed; one only a person can file goes to the log as a problem. */
  List<Owed> owed(List<Solved> fixed, Signed signed, RunLog log) {
    if (!settings.autopsies() || !store.exists()) {
      return List.of();
    }
    autopsies.owe(fixed, LocalDate.now(clock));
    AutopsyDesk.Settled settled = autopsies.settle();
    settled.awaiting().forEach(id -> log.waits("autopsy with no rule", "the autopsy .cerco/autopsies/pending/" + id + ".md says no rule "
        + "could catch its case (`none:`), and only a person accepts that: read it and sign with `mvn cerco:approve`, "
        + "or have it propose a rule"));
    List<Owed> owed = new ArrayList<>(settled.owed());
    owed.addAll(autopsies.unbuilt(rules.known(), signed.valid() ? settings.declinedRules() : List.of()));
    return owed;
  }
}
