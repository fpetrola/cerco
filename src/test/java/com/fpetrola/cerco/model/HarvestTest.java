package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What one run of one rule produced: its findings without a baseline, and who settles or freezes it. */
class HarvestTest {
  private final Finding found = Key.of("src/main/java/p/A.java", "p.A").finding("no-switch", 3, "a switch");
  private final Measure small = new Measure(Key.of("src/main/java/p/A.java", "file"), "src/main/java/p/A.java", 1,
      40, "40 lines");
  private final Measure big = new Measure(Key.of("src/main/java/p/B.java", "file"), "src/main/java/p/B.java", 1,
      420, "420 lines");

  @Test
  void foundFindingsAreTheFindings() {
    assertEquals(List.of(found), new FoundHarvest("no-switch", List.of(found)).findings());
  }

  @Test
  void measuredFindingsAreWhatGoesOverTheDefaultCeiling() {
    assertEquals(List.of(big.over(400, "file-length")),
        new MeasuredHarvest("file-length", 400, List.of(small, big)).findings());
  }

  @Test
  void aHarvestKeepsItsOwnCopy() {
    List<Finding> kept = new ArrayList<>(List.of(found));
    FoundHarvest harvest = new FoundHarvest("no-switch", kept);
    kept.clear();
    assertEquals(List.of(found), harvest.findings());
  }

  @Test
  void eachHarvestIsSettledAndFrozenByItsOwnKindOfBookkeeping() {
    Keeper keeper = new Keeper();
    FoundHarvest counted = new FoundHarvest("no-switch", List.of(found));
    MeasuredHarvest measured = new MeasuredHarvest("file-length", 400, List.of(small, big));
    assertEquals(new Settled(List.of(found), 1, 2), counted.settleWith(keeper));
    assertEquals(new Settled(List.of(), 3, 4), measured.settleWith(keeper));
    assertEquals(5, counted.freezeWith(keeper));
    assertEquals(6, measured.freezeWith(keeper));
    assertEquals(List.of("counted no-switch", "ceilinged file-length", "freeze counted no-switch",
        "freeze ceilinged file-length"), keeper.told);
  }

  @Test
  void settlingsAddUpAcrossRules() {
    Finding other = Key.of("src/main/java/p/B.java", "p.B").finding("no-cast", 5, "a cast");
    assertEquals(new Settled(List.of(found, other), 3, 5),
        Settled.NOTHING.plus(new Settled(List.of(found), 1, 2)).plus(new Settled(List.of(other), 2, 3)));
  }

  private static final class Keeper implements Bookkeeper {
    private final List<String> told = new ArrayList<>();

    @Override
    public Settled counted(FoundHarvest harvest) {
      told.add("counted " + harvest.rule());
      return new Settled(harvest.findings(), 1, 2);
    }

    @Override
    public Settled ceilinged(MeasuredHarvest harvest) {
      told.add("ceilinged " + harvest.rule());
      return new Settled(List.of(), 3, 4);
    }

    @Override
    public int freezeCounted(FoundHarvest harvest) {
      told.add("freeze counted " + harvest.rule());
      return 5;
    }

    @Override
    public int freezeCeilinged(MeasuredHarvest harvest) {
      told.add("freeze ceilinged " + harvest.rule());
      return 6;
    }
  }
}
