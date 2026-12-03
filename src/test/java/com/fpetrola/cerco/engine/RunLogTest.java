package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Notes and problems come out in the order the steps said them, and the log keeps its own lists. Every problem
 * waits for a person. */
class RunLogTest {

  @Test
  void keepsEachInTheOrderItWasSaid() {
    RunLog log = new RunLog();
    log.waitEach("unsigned exemptions or configuration", List.of("exemptions unsigned"));
    log.note("rule arrived");
    log.waits("autopsy with no rule", "autopsy awaits");
    log.noteEach(List.of("proposal lacks why", "proposal lacks test"));
    assertEquals(List.of("rule arrived", "proposal lacks why", "proposal lacks test"), log.notes());
    assertEquals(List.of("exemptions unsigned", "autopsy awaits"), log.problems());
  }

  @Test
  void whatWaitsForAPersonIsAProblemAndIsKeptWithWhatItIs() {
    RunLog log = new RunLog();
    log.waits("surface proposal", "the proposal is complete");
    log.waitEach("baseline change", List.of("rules gone", "defaults changed"));
    assertEquals(List.of("the proposal is complete", "rules gone", "defaults changed"), log.problems());
    assertEquals(List.of(new Waiting("surface proposal", "the proposal is complete"),
        new Waiting("baseline change", "rules gone"), new Waiting("baseline change", "defaults changed")),
        log.forPerson());
  }

  @Test
  void handsOutCopies() {
    RunLog log = new RunLog();
    log.note("one");
    assertThrows(UnsupportedOperationException.class, () -> log.notes().add("two"));
    assertEquals(List.of(), log.problems());
  }
}
