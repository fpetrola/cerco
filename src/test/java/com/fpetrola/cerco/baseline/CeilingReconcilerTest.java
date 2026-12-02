package com.fpetrola.cerco.baseline;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Measure;
import com.fpetrola.cerco.model.MeasuredHarvest;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CeilingReconcilerTest {
  private final CeilingReconciler reconciler = new CeilingReconciler();

  private MeasuredHarvest harvest(Measure... measures) {
    return new MeasuredHarvest("file-length", 400, List.of(measures));
  }

  private Measure measure(String file, int value) {
    return new Measure(Key.of(file, "file"), file, 1, value, value + " lines");
  }

  @Test
  void ceilingsComeDownNeverUpAndVanishUnderTheDefault() {
    Map<String, Integer> stored = Map.of("f1|file", 500, "f2|file", 450, "gone|file", 600, "other/x|file", 900);
    CeilingReconciler.Outcome outcome = reconciler.reconcile(
        harvest(measure("f1", 480), measure("f2", 470), measure("f3", 410), measure("f4", 100)), stored,
        Set.of("f1", "f2", "f3", "f4", "gone"), Map.of());
    assertEquals(2, outcome.fresh().size());
    assertEquals("f2|file", outcome.fresh().get(0).key().text());
    assertEquals("470 lines (ceiling 450)", outcome.fresh().get(0).detail());
    assertEquals("410 lines (ceiling 400)", outcome.fresh().get(1).detail());
    assertEquals(Map.of("f1|file", 480, "f2|file", 450, "other/x|file", 900), outcome.updated());
    assertEquals(1, outcome.solved());
    assertEquals(2, outcome.frozen());
  }

  @Test
  void freezingKeepsOnlyWhatIsOverTheDefault() {
    assertEquals(Map.of("big|file", 401), reconciler.freeze(harvest(measure("big", 401), measure("ok", 400))));
  }

  /** a file moved to another module keeps its ceiling under the new path: it is the same code, not a new finding */
  @Test
  void aCeilingWhoseFileMovedStaysUnderTheNewPathAndIsNotSolved() {
    String from = "old/src/main/java/p/A.java", to = "new/src/main/java/p/A.java";
    Map<String, Integer> departed = Map.of(from + "|file", 536, "old/src/main/java/p/B.java|file", 450);
    CeilingReconciler.Outcome outcome = reconciler.reconcile(harvest(measure(to, 536)), Map.of(), Set.of(to),
        departed);
    assertEquals(List.of(), outcome.fresh());
    assertEquals(Map.of(to + "|file", 536), outcome.updated());
    assertEquals(java.util.Set.of(from + "|file"), outcome.carried());
    assertEquals(0, outcome.solved());
  }
}
