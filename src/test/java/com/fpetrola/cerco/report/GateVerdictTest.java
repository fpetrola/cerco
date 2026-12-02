package com.fpetrola.cerco.report;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The three ways a gate run ends: green, red that a hook lets pass because only a person can clear it, and red. */
class GateVerdictTest {
  private final ConsoleReport report = new ConsoleReport(new RuleCatalog(Settings.DEFAULTS), Map.of());
  private final Finding switchy = Key.of("src/main/java/p/A.java", "p.A.f(int)", "switch")
      .finding("no-switch", 3, "a switch");

  /** Every line said, prefixed by how loud. */
  private static final class Heard implements Voice {
    private final List<String> lines = new ArrayList<>();

    @Override
    public void info(String text) {
      lines.add("info: " + text);
    }

    @Override
    public void warn(String text) {
      lines.add("warn: " + text);
    }

    @Override
    public void error(String text) {
      lines.add("error: " + text);
    }
  }

  private Outcome outcome(List<Finding> fresh, List<String> problems) {
    return new Outcome("reactor", 1, fresh, List.of(), 0, 0, List.of(), List.of(), problems, 7, List.of());
  }

  @Test
  void greenIsSaidAsInformationAndFailsNothing() {
    Heard heard = new Heard();
    Outcome green = outcome(List.of(), List.of());
    assertEquals(Optional.empty(), new GateVerdict(report, false).told(green, heard));
    assertEquals(List.of("info: " + report.render(green).strip()), heard.lines);
  }

  @Test
  void aHookLetsPassWhatOnlyAPersonCanClear() {
    Heard heard = new Heard();
    Outcome unsigned = outcome(List.of(), List.of("exemptions.yaml is not approved"));
    assertEquals(Optional.empty(), new GateVerdict(report, true).told(unsigned, heard));
    assertEquals(List.of("warn: " + report.render(unsigned).strip(), "warn: cerco: nothing here is the agent's to "
        + "fix, so the hook lets this pass; the build will not until a human signs with `mvn cerco:approve`"),
        heard.lines);
  }

  @Test
  void theBuildDoesNotLetPassWhatOnlyAPersonCanClear() {
    Heard heard = new Heard();
    Outcome unsigned = outcome(List.of(), List.of("exemptions.yaml is not approved"));
    assertEquals(Optional.of("cerco: 0 new finding(s), 0 autopsy(ies) owed and 1 problem(s) in reactor; the report "
        + "is above"), new GateVerdict(report, false).told(unsigned, heard));
    assertEquals(List.of("error: " + report.render(unsigned)), heard.lines);
  }

  @Test
  void aNewFindingIsRedEvenForAHook() {
    Heard heard = new Heard();
    Outcome red = outcome(List.of(switchy), List.of());
    assertEquals(Optional.of("cerco: 1 new finding(s), 0 autopsy(ies) owed and 0 problem(s) in reactor; the report "
        + "is above"), new GateVerdict(report, true).told(red, heard));
    assertEquals(List.of("error: " + report.render(red)), heard.lines);
  }
}
