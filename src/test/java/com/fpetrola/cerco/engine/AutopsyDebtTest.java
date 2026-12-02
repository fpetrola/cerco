package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fpetrola.cerco.autopsy.AutopsyDesk;
import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.exemptions.ExemptionsFile;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What was fixed owes an autopsy once a baseline exists and autopsies are on; otherwise nothing is owed. */
class AutopsyDebtTest {
  private static final List<Solved> FIXED = List.of(new Solved("no-switch", List.of("src/main/java/p/A.java|p.A|switch")));
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-20T00:00:00Z"), ZoneOffset.UTC);
  private final RuleCatalog rules = new RuleCatalog(Settings.DEFAULTS);

  private Settings autopsies(boolean on) {
    Settings d = Settings.DEFAULTS;
    return new Settings(d.fileCeiling(), d.methodCeiling(), d.utilitySuffixes(), d.factoryPrefixes(),
        d.generatedGlobs(), d.maxExemptions(), d.includeTests(), d.disabledRules(), on, d.declinedRules(),
        d.sealedSurface());
  }

  private List<?> owed(Path root, Settings settings, RunLog log) {
    Layout layout = new Layout(root);
    BaselineStore store = new BaselineStore(layout.baseline());
    Signed signed = new Signing(new ExemptionsFile(layout.exemptions(), rules.ids(), 10), layout.approved(),
        settings).signed();
    return new AutopsyDebt(settings, rules, store, new AutopsyDesk(layout, rules.ids(), store), clock)
        .owed(FIXED, signed, log);
  }

  @Test
  void withNoBaselineNothingIsOwed(@TempDir Path root) {
    RunLog log = new RunLog();
    assertEquals(List.of(), owed(root, autopsies(true), log));
    assertFalse(Files.exists(root.resolve(".cerco/autopsies")));
  }

  @Test
  void withAutopsiesOffNothingIsOwed(@TempDir Path root) {
    new BaselineStore(new Layout(root).baseline()).markFrozen(LocalDate.of(2026, 11, 1), List.of("no-switch"));
    RunLog log = new RunLog();
    assertEquals(List.of(), owed(root, autopsies(false), log));
    assertEquals(List.of(), log.problems());
  }

  @Test
  void onceFrozenWhatWasFixedOwesAnAutopsy(@TempDir Path root) {
    new BaselineStore(new Layout(root).baseline()).markFrozen(LocalDate.of(2026, 11, 1), List.of("no-switch"));
    RunLog log = new RunLog();
    assertEquals(1, owed(root, autopsies(true), log).size());
    assertEquals(List.of(), log.problems());
  }
}
