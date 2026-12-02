package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.MissingModel;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** What a rule says of itself, as a value: how it explains itself, how it heads its findings, what it answers. */
class RuleCardTest {
  private final Hypothesis apart = new Hypothesis(MissingModel.CONCEPT_WITHOUT_A_CLASS, "fields go together",
      "extract the class");
  private final RuleCard card = new RuleCard("file-length", "cohesion", "a long file", "split it",
      new Diagnosis("a Helper", apart));

  @Test
  void aCardWithoutDiagnosisSuspectsNothingAndAnswersOnlyItsId() {
    RuleCard plain = new RuleCard("parseable", "sees all", "a file it cannot read", "fix the syntax");
    assertFalse(plain.diagnosis().says());
    assertEquals("", plain.diagnosis().notAFix());
    assertEquals(Set.of("parseable"), plain.answers().collect(Collectors.toSet()));
  }

  @Test
  void aCardAnswersItsIdAndWhatItAlsoAnswers() {
    RuleCard plural = new RuleCard("plural-name", "p", "d", "r", new Diagnosis(""), Set.of("frozen-name-kept"));
    assertEquals(Set.of("plural-name", "frozen-name-kept"), plural.answers().collect(Collectors.toSet()));
  }

  @Test
  void explainedItSaysWhatItProtectsWhatItCatchesWhatToDoAndWhatItMayHide() {
    assertEquals("\nfile-length  (frozen: 3)\n  principle: cohesion\n  what: a long file\n  do: split it\n"
        + "  may hide concept-without-a-class: when fields go together -> extract the class\n", card.explained(3));
  }

  @Test
  void itsDiagnosisSaysEachSuspectedModelOnALineOfItsOwn() {
    assertEquals("    concept-without-a-class: when fields go together -> extract the class\n",
        card.diagnosis().suspects("    "));
    assertEquals("", new Diagnosis("").suspects("    "));
  }

  @Test
  void aboveItsFindingsItSaysThePrincipleAndWhatToDo() {
    assertEquals("  principle: cohesion\n  do: split it\n", card.told());
  }

  @Test
  void diagnosedItKeepsWhatItSaysAndSuspectsWhatItIsGiven() {
    RuleCard decided = new RuleCard("no-switch", "p", "d", "r").diagnosed(new Diagnosis("a map", apart));
    assertEquals(List.of(apart), decided.diagnosis().hypotheses());
    assertEquals("no-switch", decided.id());
    assertTrue(decided.alsoAnswers().isEmpty());
  }

  @Test
  void aFindingOfARuleSuspectingOneModelReadsAsThatModel() {
    Finding plain = Key.of("A.java", "file").finding("file-length", 1, "500 lines");
    assertEquals(apart.itself(), card.settle(plain).reading().orElseThrow());
  }
}
