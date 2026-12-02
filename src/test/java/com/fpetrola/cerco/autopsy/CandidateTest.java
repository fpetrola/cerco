package com.fpetrola.cerco.autopsy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class CandidateTest {

  @Test
  void theFirstLineSaysWhichCandidateItIsAndWhatItNames() {
    assertEquals(new Candidate.Proposed("kind-without-type"), Candidate.parse("rule: kind-without-type and more"));
    assertEquals(new Candidate.CoveredBy("no-switch"), Candidate.parse("covered-by:   no-switch because"));
    assertEquals(new Candidate.SameAs("2026-11-01-no-cast"), Candidate.parse("same-as: 2026-11-01-no-cast"));
    assertEquals(new Candidate.None("nothing could tell"), Candidate.parse("none: nothing could tell"));
    assertEquals(new Candidate.Proposed(""), Candidate.parse("rule:"));
    assertEquals(new Candidate.Unstated(), Candidate.parse("a rule that would see it"));
    assertEquals(new Candidate.Unstated(), Candidate.parse(""));
  }

  @Test
  void onlyNoneDeclines() {
    assertTrue(Candidate.parse("none: why").declines());
    assertFalse(Candidate.parse("rule: x").declines());
    assertFalse(Candidate.parse("same-as: x").declines());
    assertFalse(Candidate.parse("").declines());
  }

  @Test
  void aRuleProposesItselfAndSameAsTheRuleOfTheAutopsyItFollows() {
    assertEquals("x", Candidate.parse("rule: x").proposes(id -> Optional.of("never asked")));
    assertEquals("y", Candidate.parse("same-as: a").proposes(id -> Optional.of(id.equals("a") ? "y" : "")));
    assertEquals("", Candidate.parse("same-as: a").proposes(id -> Optional.empty()));
    assertEquals("", Candidate.parse("same-as:").proposes(id -> Optional.of("never asked")));
    assertEquals("", Candidate.parse("covered-by: x").proposes(id -> Optional.of("never asked")));
    assertEquals("", Candidate.parse("none: x").proposes(id -> Optional.of("never asked")));
  }
}
