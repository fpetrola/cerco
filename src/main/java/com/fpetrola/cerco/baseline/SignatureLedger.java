package com.fpetrola.cerco.baseline;

import com.fpetrola.cerco.model.Harvest;
import com.fpetrola.cerco.model.Ledger;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.model.Settled;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * The ledger of a rule whose way out is a person's signature, not a baseline: it freezes nothing, needs no place in
 * the freeze, and settles every finding as awaiting the signature, never as new.
 */
final class SignatureLedger implements Ledger {

  @Override
  public int freeze(Harvest harvest) {
    return 0;
  }

  @Override
  public Settled reconcile(Harvest harvest, Retention retention, BiConsumer<String, List<String>> solved) {
    return new Settled(List.of(), harvest.findings(), 0, 0);
  }

  @Override
  public int frozenCount() {
    return 0;
  }

  @Override
  public boolean keeps() {
    return false;
  }

  @Override
  public boolean adopted(Set<String> frozenRules) {
    return true;
  }
}
