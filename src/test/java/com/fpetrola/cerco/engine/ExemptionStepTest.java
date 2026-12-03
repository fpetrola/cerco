package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.exemptions.ExemptionsFile;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What is wrong with the exemptions is told first; unsigned, they leave the fresh findings untouched. */
class ExemptionStepTest {
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-20T00:00:00Z"), ZoneOffset.UTC);
  private final Finding fresh = new Finding("no-switch", "src/main/java/p/A.java", 3,
      Key.parse("src/main/java/p/A.java|p.A|switch"), "switch");

  private ExemptionStep step(Path root) {
    Layout layout = new Layout(root);
    RuleCatalog rules = new RuleCatalog(Settings.DEFAULTS);
    return new ExemptionStep(new Signing(new ExemptionsFile(layout.exemptions(), rules.ids(), 10), layout.approved(),
        Settings.DEFAULTS), "1.0", clock);
  }

  @Test
  void withNoExemptionsNothingIsWrongAndTheFindingsStayFresh(@TempDir Path root) {
    RunLog log = new RunLog();
    ExemptionStep step = step(root);
    Signed signed = step.signed(log);
    assertEquals(List.of(), log.problems());
    assertEquals(List.of(fresh), step.applied(signed, List.of(fresh), new FullScope("all", List.of())).remaining());
  }

  @Test
  void unsignedExemptionsAreAProblemAndSpeakForNothing(@TempDir Path root) throws IOException {
    Path exemptions = new Layout(root).exemptions();
    Files.createDirectories(exemptions.getParent());
    Files.writeString(exemptions, "exemptions:\n  - rule: no-switch\n    file: src/main/java/p/A.java\n"
        + "    reason: a reason long enough to be read as one\n    expires: 2027-01-01\n");
    RunLog log = new RunLog();
    ExemptionStep step = step(root);
    Signed signed = step.signed(log);
    assertFalse(log.problems().isEmpty());
    assertFalse(signed.valid());
    assertTrue(step.applied(signed, List.of(fresh), new FullScope("all", List.of())).exempted().isEmpty());
  }

  /** What is wrong in exemptions.yaml itself is a person's to mend: the file is sealed. */
  @Test
  void aWrongExemptionWaitsForAPerson(@TempDir Path root) throws IOException {
    Path exemptions = new Layout(root).exemptions();
    Files.createDirectories(exemptions.getParent());
    Files.writeString(exemptions, "exemptions:\n  - rule: no-such-rule\n    target: src/main/java/p/A.java\n"
        + "    reason: a reason long enough to be read as one\n    category: migration\n    until: 2027-01-01\n");
    RunLog log = new RunLog();
    step(root).signed(log);
    List<String> wrong = log.problems().stream().filter(problem -> problem.startsWith("exemption #1")).toList();
    assertEquals(1, wrong.size(), log.problems().toString());
    assertTrue(log.forPerson().contains(new Waiting(Waiting.EXEMPTIONS, wrong.get(0))), log.forPerson().toString());
    assertEquals(log.problems().size(), log.forPerson().size(), log.forPerson().toString());
  }
}
