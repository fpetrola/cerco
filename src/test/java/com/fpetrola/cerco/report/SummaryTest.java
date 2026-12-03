package com.fpetrola.cerco.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fpetrola.cerco.autopsy.Owed;
import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The one line a person sees of a red: what is wrong, counted, and where the whole report is. */
class SummaryTest {
  private static final String WHERE = "target/cerco/quick.txt";

  private Finding finding(String rule, String file, int line) {
    return new Finding(rule, file, line, Key.parse(file + "|m" + line), "detail " + line);
  }

  private Outcome outcome(List<Finding> fresh, List<Owed> owed, List<String> problems) {
    return new Outcome("quick", 2, fresh, List.of(), 0, 0, owed, List.of("a note"), problems, 1234, List.of());
  }

  private String line(Outcome outcome) {
    return new Summary(outcome, WHERE).line();
  }

  @Test
  void twoFindingsInOneFileCountOneFile() {
    Outcome red = outcome(List.of(finding("no-switch", "A.java", 1), finding("no-switch", "A.java", 9),
        finding("plural-name", "B.java", 3)), List.of(), List.of());
    assertEquals("cerco RED in quick: 3 new finding(s) in 2 file(s) (no-switch, plural-name) — full report in "
        + WHERE, line(red));
  }

  @Test
  void thePartsThatAreZeroAreLeftOut() {
    Outcome owing = outcome(List.of(), List.of(new Owed("id", "no-switch", "form.md", List.of())), List.of());
    assertEquals("cerco RED in quick: 1 autopsy(ies) owed — full report in " + WHERE, line(owing));
    Outcome troubled = outcome(List.of(), List.of(), List.of("one", "two"));
    assertEquals("cerco RED in quick: 2 problem(s) — full report in " + WHERE, line(troubled));
  }

  @Test
  void everyPartThatIsNotZeroIsSaidInOrder() {
    Outcome all = outcome(List.of(finding("no-cast", "A.java", 1)),
        List.of(new Owed("id", "no-switch", "form.md", List.of())), List.of("one"));
    assertEquals("cerco RED in quick: 1 new finding(s) in 1 file(s) (no-cast), 1 autopsy(ies) owed, 1 problem(s) — "
        + "full report in " + WHERE, line(all));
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
}
