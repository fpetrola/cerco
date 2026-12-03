package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.autopsy.Owed;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What a person alone clears is among the problems, and the rest of them is said in one place. */
class OutcomeTest {
  private static final Waiting PROPOSAL = new Waiting("surface proposal", "the proposal is complete");
  private final Finding switchy = Key.of("src/main/java/p/A.java", "p.A.f(int)", "switch")
      .finding("no-switch", 3, "a switch");

  private static Outcome outcome(List<Finding> fresh, List<Owed> owed, List<String> problems,
      List<Waiting> forPerson) {
    return new Outcome("reactor", 1, fresh, List.of(), 0, 0, owed, List.of(), problems, 7, List.of(), forPerson);
  }

  @Test
  void theOtherProblemsAreThoseNoPersonWaitsFor() {
    Outcome mixed = outcome(List.of(), List.of(), List.of("exemption #1 covers nothing", "the proposal is complete",
        "a second"), List.of(PROPOSAL));
    assertEquals(List.of("exemption #1 covers nothing", "a second"), mixed.otherProblems());
  }

  @Test
  void aProblemSaidTwiceAndWaitedForOnceLeavesOneOther() {
    Outcome twice = outcome(List.of(), List.of(), List.of("the proposal is complete", "the proposal is complete"),
        List.of(PROPOSAL));
    assertEquals(List.of("the proposal is complete"), twice.otherProblems());
  }

  @Test
  void whatAPersonWaitsForMustBeAProblem() {
    assertThrows(IllegalArgumentException.class,
        () -> outcome(List.of(), List.of(), List.of("something else"), List.of(PROPOSAL)));
    assertThrows(IllegalArgumentException.class,
        () -> outcome(List.of(), List.of(), List.of("the proposal is complete"), List.of(PROPOSAL, PROPOSAL)));
  }

  @Test
  void onlyAPersonCanClearARedWhoseEveryProblemWaitsForOne() {
    assertTrue(outcome(List.of(), List.of(), List.of("the proposal is complete"), List.of(PROPOSAL))
        .onlyAPersonCanClear());
  }

  @Test
  void anythingTheAgentCanFixIsNotOnlyAPersons() {
    assertFalse(outcome(List.of(), List.of(), List.of(), List.of()).onlyAPersonCanClear());
    assertFalse(outcome(List.of(), List.of(), List.of("exemption #1 covers nothing"), List.of())
        .onlyAPersonCanClear());
    assertFalse(outcome(List.of(), List.of(), List.of("the proposal is complete", "exemption #1 covers nothing"),
        List.of(PROPOSAL)).onlyAPersonCanClear());
    assertFalse(outcome(List.of(switchy), List.of(), List.of("the proposal is complete"), List.of(PROPOSAL))
        .onlyAPersonCanClear());
    assertFalse(outcome(List.of(), List.of(new Owed("id", "no-switch", "form.md", List.of())),
        List.of("the proposal is complete"), List.of(PROPOSAL)).onlyAPersonCanClear());
  }
}
