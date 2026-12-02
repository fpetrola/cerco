package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.model.LedgerShelf;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.Hypothesis;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCard;
import com.fpetrola.cerco.surface.Reach;
import java.nio.file.Path;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What every rule says of itself, byte for byte: the active ones, the candidates and the sealed surface. */
class RuleCardGoldenTest {
  /**
   * Where a rule's ledger is asked whether the baseline keeps the rule: one a freeze from nothing has to cover. Asking
   * it reads nothing, so the store is never there.
   */
  private static final LedgerShelf SHELF = new BaselineStore(Path.of("no-baseline"));

  @Test
  void everyRuleSaysTheSame(@TempDir Path seal) {
    StringBuilder out = new StringBuilder();
    new GoldenRun(Settings.DEFAULTS, Reach.PROMISES).rules(seal).forEach(rule -> card(rule, out));
    new Golden().assertMatches("rule-cards.txt", out.toString());
  }

  private void card(Rule rule, StringBuilder out) {
    RuleCard card = rule.card();
    out.append("id: ").append(card.id()).append('\n')
        .append("  principle: ").append(card.principle()).append('\n')
        .append("  description: ").append(card.description()).append('\n')
        .append("  remedy: ").append(card.remedy()).append('\n');
    for (Hypothesis hypothesis : card.diagnosis().hypotheses()) {
      out.append("  hypothesis: ").append(hypothesis.model().id()).append('\n')
          .append("    when: ").append(hypothesis.when()).append('\n')
          .append("    then: ").append(hypothesis.then()).append('\n');
    }
    out.append("  notAFix: ").append(card.diagnosis().notAFix()).append('\n')
        .append("  alsoAnswers: ").append(new TreeSet<>(card.alsoAnswers())).append('\n')
        .append("  perFile: ").append(rule.perFile()).append('\n')
        .append("  baselined: ").append(rule.ledgerIn(SHELF).keeps()).append("\n\n");
  }
}
