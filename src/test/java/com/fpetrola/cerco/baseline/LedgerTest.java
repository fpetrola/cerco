package com.fpetrola.cerco.baseline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.FoundHarvest;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Ledger;
import com.fpetrola.cerco.model.Measure;
import com.fpetrola.cerco.model.MeasuredHarvest;
import com.fpetrola.cerco.model.Narrowing;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.model.Settled;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Each kind of ledger freezes, reconciles and counts its own rule's baseline, in its own file. */
class LedgerTest {
  private static final String A = "src/main/java/p/A.java";
  private static final String B = "src/main/java/p/B.java";
  private final List<String> solved = new ArrayList<>();
  private final BiConsumer<String, List<String>> told = (rule, keys) -> solved.add(rule + " " + keys);

  private Retention whole(Path root, String... files) {
    return new Retention(Set.of(files), true, (rule, file) -> false, root);
  }

  private Measure measure(String file, int value) {
    return new Measure(Key.of(file, "file"), file, 1, value, value + " lines");
  }

  @Test
  void aCountedLedgerAdoptsWhatArrivedAndTellsWhatWasSolved(@TempDir Path root) {
    BaselineStore store = new BaselineStore(root);
    store.markFrozen(LocalDate.of(2026, 11, 9), List.of());
    CountedLedger ledger = store.counted("no-switch", Narrowing.NEVER);
    assertTrue(ledger.keeps());
    assertFalse(ledger.adopted(store.frozenRules()));
    FoundHarvest two = new FoundHarvest(List.of(Key.of(A, "s").finding("no-switch", 1, "a"),
        Key.of(B, "s").finding("no-switch", 2, "b")));
    assertEquals(new Settled(List.of(), 0, 2), ledger.reconcile(two, whole(root, A, B), told));
    assertTrue(ledger.adopted(store.frozenRules()));
    assertEquals(2, ledger.frozenCount());
    assertEquals(List.of(), solved);
    FoundHarvest one = new FoundHarvest(List.of(Key.of(A, "s").finding("no-switch", 1, "a")));
    assertEquals(new Settled(List.of(), 1, 1), ledger.reconcile(one, whole(root, A, B), told));
    assertEquals(List.of("no-switch [" + B + "|s]"), solved);
    assertTrue(ledger.holdsAnyIn(Set.of(A)));
    assertFalse(ledger.holdsAnyIn(Set.of(B)));
  }

  @Test
  void withNoBaselineNothingIsWrittenAndEveryFindingIsNew(@TempDir Path root) {
    BaselineStore store = new BaselineStore(root);
    Ledger ledger = store.counted("no-switch", Narrowing.NEVER);
    FoundHarvest one = new FoundHarvest(List.of(Key.of(A, "s").finding("no-switch", 1, "a")));
    assertEquals(1, ledger.reconcile(one, whole(root, A), told).fresh().size());
    assertEquals(0, ledger.frozenCount());
    assertEquals(1, ledger.freeze(one));
    assertEquals(1, ledger.frozenCount());
  }

  @Test
  void aCeilingLedgerSolvesWhatLeftAndCarriesWhatMoved(@TempDir Path root) {
    BaselineStore store = new BaselineStore(root);
    store.markFrozen(LocalDate.of(2026, 11, 9), List.of("file-length"));
    CeilingLedger ledger = store.ceilinged("file-length", 400);
    String from = "old/src/main/java/p/A.java", to = "new/src/main/java/p/A.java";
    ledger.write(Map.of(from + "|file", 536, "old/src/main/java/p/C.java|file", 450));
    Settled settled = ledger.reconcile(new MeasuredHarvest("file-length", 400, List.of(measure(to, 536))),
        whole(root, to), told);
    assertEquals(new Settled(List.of(), 1, 0), settled);
    assertEquals(Map.of(to + "|file", 536), ledger.frozen());
    assertEquals(List.of("file-length []"), solved);
  }

  @Test
  void aCeilingLedgerFreezesWhatIsOverTheDefault(@TempDir Path root) {
    CeilingLedger ledger = new BaselineStore(root).ceilinged("file-length", 400);
    assertTrue(ledger.keeps());
    assertEquals(1, ledger.freeze(new MeasuredHarvest("file-length", 400, List.of(measure(A, 401),
        measure(B, 400)))));
    assertEquals(Map.of(A + "|file", 401), ledger.frozen());
    assertEquals(1, ledger.frozenCount());
  }

  @Test
  void aSignatureLedgerFreezesNothingAndLeavesEveryFindingToTheSignature(@TempDir Path root) {
    BaselineStore store = new BaselineStore(root);
    store.markFrozen(LocalDate.of(2026, 11, 9), List.of());
    Ledger ledger = store.signed();
    FoundHarvest one = new FoundHarvest(List.of(Key.of(A, "f()").finding("sealed-surface", 1, "unsigned")));
    assertFalse(ledger.keeps());
    assertTrue(ledger.adopted(Set.of()));
    assertEquals(0, ledger.freeze(one));
    assertEquals(new Settled(List.of(), one.findings(), 0, 0), ledger.reconcile(one, whole(root, A), told));
    assertEquals(0, ledger.frozenCount());
    assertEquals(Set.of(), store.frozenRules());
    assertEquals(List.of(), solved);
  }
}
