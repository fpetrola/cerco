package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Before a freeze every rule is judged; after it, those the freeze never saw are adopted as the scope says. */
class AdoptionTest {
  private final List<Rule> active = new RuleCatalog(Settings.DEFAULTS).perFile();

  @Test
  void withNoBaselineEveryActiveRuleIsJudgedAndNothingIsNoted(@TempDir Path dir) {
    RunLog log = new RunLog();
    assertEquals(active, new Adoption(new BaselineStore(dir)).judged(active, new PartialScope("quick", List.of()), log));
    assertEquals(List.of(), log.notes());
  }

  @Test
  void aRuleTheFreezeNeverSawIsAdoptedByAWholeRunAndSkippedByAPart(@TempDir Path dir) {
    BaselineStore store = new BaselineStore(dir);
    store.markFrozen(LocalDate.of(2026, 11, 1), active.subList(1, active.size()).stream().map(Rule::id).toList());
    RunLog whole = new RunLog();
    assertEquals(active, new Adoption(store).judged(active, new FullScope("all", List.of()), whole));
    assertTrue(whole.notes().get(0).startsWith("rule " + active.get(0).id() + " is new"), whole.notes().toString());
    RunLog part = new RunLog();
    assertEquals(active.subList(1, active.size()),
        new Adoption(store).judged(active, new PartialScope("quick", List.of()), part));
    assertTrue(part.notes().get(0).endsWith(active.get(0).id()), part.notes().toString());
  }

  @Test
  void whenTheFreezeSawEveryRuleNothingIsNoted(@TempDir Path dir) {
    BaselineStore store = new BaselineStore(dir);
    store.markFrozen(LocalDate.of(2026, 11, 1), active.stream().map(Rule::id).toList());
    RunLog log = new RunLog();
    assertEquals(active, new Adoption(store).judged(active, new PartialScope("quick", List.of()), log));
    assertEquals(List.of(), log.notes());
  }
}
