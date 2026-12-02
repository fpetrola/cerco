package com.fpetrola.cerco.report;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.exemptions.ExemptionsFile;
import com.fpetrola.cerco.rules.Rules;

/** Every rule the gate applies, what it protects, how to satisfy it, and how much of it the baseline froze. */
public final class ExplainText {

  public String render(Rules rules, BaselineStore store) {
    StringBuilder out = new StringBuilder("cerco rules (baseline frozen on "
        + store.frozenOn().orElse("never") + "):\n");
    rules.each(rule -> {
      int frozen = rule.asBudget().map(budget -> store.readCeilings(budget.id()).size())
          .orElseGet(() -> store.read(rule.id()).total());
      out.append("\n").append(rule.id()).append("  (frozen: ").append(frozen).append(")\n")
          .append("  principle: ").append(rule.principle()).append('\n')
          .append("  what: ").append(rule.description()).append('\n')
          .append("  do: ").append(rule.remedy()).append('\n');
      rule.diagnosis().hypotheses().forEach(hypothesis -> out.append("  may hide ").append(hypothesis.line())
          .append('\n'));
    });
    out.append("\nExemptions: .cerco/sealed/exemptions.yaml, each with a rule, a target glob, a reason, a category "
        + "(false-positive, migration, decision) and one limit (until, untilVersion or budget), signed by a human "
        + "with `mvn cerco:approve` at a terminal. The file looks like this:\n\n")
        .append(ExemptionsFile.EXAMPLE);
    return out.toString();
  }
}
