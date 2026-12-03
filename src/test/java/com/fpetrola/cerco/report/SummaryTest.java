package com.fpetrola.cerco.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.autopsy.Owed;
import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.Waiting;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * The one line a person sees of a red: what only they can clear first, then what is wrong, named when it is one or
 * two findings and counted when more, and where the whole report is.
 */
class SummaryTest {
  private static final String WHERE = "target/cerco/quick.txt";
  private static final String PROPOSAL = ".cerco/surface/pending/proposal.md is complete: a person reads it and signs "
      + "with `mvn cerco:approve`, or says no and the new members are taken back. Not yours; tell them and stop.";

  private Finding finding(String rule, String file, int line) {
    return new Finding(rule, file, line, Key.parse(file + "|m" + line), "detail " + line);
  }

  private Outcome outcome(List<Finding> fresh, List<Owed> owed, List<String> problems, List<Waiting> forPerson) {
    List<String> all = new ArrayList<>(forPerson.stream().map(Waiting::problem).toList());
    all.addAll(problems);
    return new Outcome("quick", 2, fresh, List.of(), 0, 0, owed, List.of("a note"), all, 1234, List.of(), forPerson);
  }

  private Outcome outcome(List<Finding> fresh, List<Owed> owed, List<String> problems) {
    return outcome(fresh, owed, problems, List.of());
  }

  private String line(Outcome outcome) {
    return new Summary(outcome, WHERE).line();
  }

  @Test
  void whatOnlyAPersonClearsLeadsAndOneFindingIsNamed() {
    Outcome red = outcome(List.of(finding("unpromised-member", "guia-kernel/src/main/java/com/fpetrola/guia/Guia.java",
        10)), List.of(), List.of(), List.of(new Waiting("surface proposal", PROPOSAL)));
    assertEquals("cerco RED in quick: waits for you: `mvn cerco:approve` (surface proposal); unpromised-member "
        + "Guia.java:10 — details in " + WHERE, line(red));
  }

  @Test
  void twoFindingsAreNamedEachWithItsSimpleFileAndLine() {
    Outcome red = outcome(List.of(finding("no-switch", "src/main/java/p/A.java", 1),
        finding("plural-name", "src/main/java/p/Things.java", 3)), List.of(), List.of());
    assertEquals("cerco RED in quick: no-switch A.java:1, plural-name Things.java:3 — details in " + WHERE, line(red));
  }

  @Test
  void moreFindingsAreCountedPerRuleTheMostFirst() {
    Outcome red = outcome(List.of(finding("no-switch", "A.java", 1), finding("no-switch", "A.java", 9),
        finding("plural-name", "B.java", 3)), List.of(), List.of());
    assertEquals("cerco RED in quick: 3 new finding(s) in 2 file(s) (2 no-switch, 1 plural-name) — details in "
        + WHERE, line(red));
  }

  @Test
  void pastFourRulesTheRestAreCounted() {
    List<Finding> found = List.of("a-rule", "b-rule", "c-rule", "d-rule", "e-rule", "f-rule").stream()
        .map(rule -> finding(rule, rule + ".java", 1)).toList();
    assertEquals("cerco RED in quick: 6 new finding(s) in 6 file(s) (1 a-rule, 1 b-rule, 1 c-rule, 1 d-rule, +2 more)"
        + " — details in " + WHERE, line(outcome(found, List.of(), List.of())));
  }

  @Test
  void eachThingAPersonClearsIsNamedOnceAndTheOtherProblemsCounted() {
    Outcome waits = outcome(List.of(), List.of(), List.of("exemption #1: wrong"),
        List.of(new Waiting("baseline change", "rules gone"), new Waiting("baseline change", "defaults changed"),
            new Waiting("unsigned exemptions or configuration", "exemptions.yaml is not approved")));
    assertEquals("cerco RED in quick: waits for you: `mvn cerco:approve` (baseline change, unsigned exemptions or "
        + "configuration); 1 other problem(s) — details in " + WHERE, line(waits));
  }

  /** Signing alone mends no exemption: the file is edited first, and the line says so. */
  @Test
  void whatAnExemptionWaitsForIsAnEditThenTheSignature() {
    Outcome waits = outcome(List.of(), List.of(), List.of(), List.of(new Waiting(Waiting.EXEMPTIONS, "expired"),
        new Waiting("surface proposal", PROPOSAL)));
    assertEquals("cerco RED in quick: waits for you: edit exemptions.yaml, then `mvn cerco:approve` (exemptions, "
        + "surface proposal) — details in " + WHERE, line(waits));
  }

  @Test
  void thePartsThatAreZeroAreLeftOut() {
    Outcome owing = outcome(List.of(), List.of(new Owed("id", "no-switch", "form.md", List.of())), List.of());
    assertEquals("cerco RED in quick: 1 autopsy(ies) owed — details in " + WHERE, line(owing));
    Outcome troubled = outcome(List.of(), List.of(), List.of("one", "two"));
    assertEquals("cerco RED in quick: 2 problem(s) — details in " + WHERE, line(troubled));
  }

  @Test
  void everyPartThatIsNotZeroIsSaidInOrder() {
    Outcome all = outcome(List.of(finding("no-cast", "A.java", 1)),
        List.of(new Owed("id", "no-switch", "form.md", List.of())), List.of("one"),
        List.of(new Waiting("surface proposal", PROPOSAL)));
    assertEquals("cerco RED in quick: waits for you: `mvn cerco:approve` (surface proposal); no-cast A.java:1; "
        + "1 autopsy(ies) owed; 1 other problem(s) — details in " + WHERE, line(all));
  }

  @Test
  void aLineTooLongIsCutWithAnEllipsisAndKeepsWhereTheReportIs() {
    List<Waiting> many = IntStream.range(0, 40).mapToObj(n -> new Waiting("a thing a person clears " + n, "p" + n))
        .toList();
    String said = line(outcome(List.of(), List.of(), List.of(), many));
    assertTrue(said.length() <= Summary.LIMIT, said.length() + ": " + said);
    assertTrue(said.endsWith("… — details in " + WHERE), said);
  }

  @Test
  void itIsOneLineWithoutTheTimeTaken() {
    Outcome red = outcome(List.of(finding("no-switch", "A.java", 1)), List.of(), List.of("a\nproblem"));
    String said = line(red);
    assertFalse(said.contains("\n"), said);
    assertFalse(said.contains("1234"), said);
    assertFalse(said.contains("ms"), said);
  }

  @Test
  void greenSaysOnlyThat() {
    assertEquals("cerco GREEN in quick", line(outcome(List.of(), List.of(), List.of())));
  }

  private Outcome labelled(String label) {
    return new Outcome(label, 2, List.of(finding("no-switch", "A.java", 1)), List.of(), 0, 0, List.of(), List.of(),
        List.of(), 1, List.of(), List.of());
  }

  @Test
  void aLabelTooLongIsCutSoTheLineStaysUnderTheLimitAndKeepsWhereTheReportIs() {
    String said = new Summary(labelled("m".repeat(400)), WHERE).line();
    assertEquals(Summary.LIMIT, said.length(), said);
    assertTrue(said.startsWith("cerco RED in mmm"), said);
    assertTrue(said.endsWith("m… — details in " + WHERE), said);
  }

  @Test
  void aPlaceTooLongIsCutAsWellSoTheLimitHolds() {
    String said = new Summary(labelled("quick"), "target/" + "d".repeat(400) + ".txt").line();
    assertEquals(Summary.LIMIT, said.length(), said);
    assertTrue(said.endsWith("…"), said);
  }

  @Test
  void aGreenWithALabelTooLongIsCutToo() {
    Outcome green = new Outcome("g".repeat(400), 0, List.of(), List.of(), 0, 0, List.of(), List.of(), List.of(), 1,
        List.of(), List.of());
    String said = new Summary(green, WHERE).line();
    assertEquals(Summary.LIMIT, said.length(), said);
    assertTrue(said.endsWith("g…"), said);
  }

  /** A lone half of a surrogate pair reads as a code point between U+D800 and U+DFFF. */
  @Test
  void aCutNeverSplitsACharacterOutsideTheBasicPlane() {
    String clef = "\uD834\uDD1E";
    for (int shift = 0; shift < 4; shift++) {
      String what = "x".repeat(shift) + clef.repeat(200);
      Outcome red = outcome(List.of(), List.of(), List.of(), List.of(new Waiting(what, "p")));
      String said = line(red);
      assertTrue(said.length() <= Summary.LIMIT, said);
      assertTrue(said.codePoints().noneMatch(cp -> cp >= 0xD800 && cp <= 0xDFFF), said);
      String labelCut = new Summary(labelled("x".repeat(shift) + clef.repeat(200)), WHERE).line();
      assertTrue(labelCut.length() <= Summary.LIMIT, labelCut);
      assertTrue(labelCut.codePoints().noneMatch(cp -> cp >= 0xD800 && cp <= 0xDFFF), labelCut);
    }
  }
}
