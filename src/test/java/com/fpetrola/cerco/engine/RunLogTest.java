package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Notes and problems come out in the order the steps said them, and the log keeps its own lists. */
class RunLogTest {

  @Test
  void keepsEachInTheOrderItWasSaid() {
    RunLog log = new RunLog();
    log.problemEach(List.of("exemptions unsigned"));
    log.note("rule arrived");
    log.problem("autopsy awaits");
    log.noteEach(List.of("proposal lacks why", "proposal lacks test"));
    assertEquals(List.of("rule arrived", "proposal lacks why", "proposal lacks test"), log.notes());
    assertEquals(List.of("exemptions unsigned", "autopsy awaits"), log.problems());
  }

  @Test
  void handsOutCopies() {
    RunLog log = new RunLog();
    log.note("one");
    assertThrows(UnsupportedOperationException.class, () -> log.notes().add("two"));
    assertEquals(List.of(), log.problems());
  }
}
