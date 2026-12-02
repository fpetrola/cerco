package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What one run of one rule produced: its findings without a baseline, and what a ledger reads of it. */
class HarvestTest {
  private final Finding found = Key.of("src/main/java/p/A.java", "p.A").finding("no-switch", 3, "a switch");
  private final Measure small = new Measure(Key.of("src/main/java/p/A.java", "file"), "src/main/java/p/A.java", 1,
      40, "40 lines");
  private final Measure big = new Measure(Key.of("src/main/java/p/B.java", "file"), "src/main/java/p/B.java", 1,
      420, "420 lines");

  @Test
  void foundFindingsAreTheFindingsAndNothingIsMeasured() {
    assertEquals(List.of(found), new FoundHarvest(List.of(found)).findings());
    assertEquals(List.of(), new FoundHarvest(List.of(found)).measures());
  }

  @Test
  void measuredFindingsAreWhatGoesOverTheDefaultCeiling() {
    MeasuredHarvest measured = new MeasuredHarvest("file-length", 400, List.of(small, big));
    assertEquals(List.of(big.over(400, "file-length")), measured.findings());
    assertEquals(List.of(small, big), measured.measures());
  }

  @Test
  void aHarvestKeepsItsOwnCopy() {
    List<Finding> kept = new ArrayList<>(List.of(found));
    FoundHarvest harvest = new FoundHarvest(kept);
    kept.clear();
    assertEquals(List.of(found), harvest.findings());
  }

  @Test
  void settlingsAddUpAcrossRules() {
    Finding other = Key.of("src/main/java/p/B.java", "p.B").finding("no-cast", 5, "a cast");
    Finding unsigned = Key.of("src/main/java/p/C.java", "p.C.f()").finding("sealed-surface", 7, "unsigned");
    assertEquals(new Settled(List.of(found, other), List.of(unsigned), 3, 5),
        Settled.NOTHING.plus(new Settled(List.of(found), 1, 2)).plus(new Settled(List.of(), List.of(unsigned), 0, 0))
            .plus(new Settled(List.of(other), 2, 3)));
  }
}
