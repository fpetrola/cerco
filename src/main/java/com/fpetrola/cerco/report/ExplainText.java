package com.fpetrola.cerco.report;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.engine.CatalogReading;
import com.fpetrola.cerco.exemptions.ExemptionsFile;
import com.fpetrola.cerco.rules.RuleCatalog;

/** Every rule the gate applies, what it protects, how to satisfy it, and how much of it the baseline froze. */
public final class ExplainText implements CatalogReading {

  @Override
  public String render(RuleCatalog rules, BaselineStore store) {
    StringBuilder out = new StringBuilder("cerco rules (baseline frozen on "
        + store.frozenOn().orElse("never") + "):\n");
    out.append(rules.explained(store));
    out.append("\nExemptions: .cerco/sealed/exemptions.yaml, each with a rule, a target glob, a reason, a category "
        + "(false-positive, migration, decision) and one limit (until, untilVersion or budget), signed by a human "
        + "with `mvn cerco:approve` at a terminal. The file looks like this:\n\n")
        .append(ExemptionsFile.EXAMPLE);
    return out.toString();
  }
}
