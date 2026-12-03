package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GateRunTest {

  @Test
  void aPassedGateHasNothingToSay() {
    GateRun run = GateRun.passed();
    assertTrue(run.green());
    assertEquals("", run.report());
    assertEquals("", run.verdict());
  }

  @Test
  void aFailedGateCarriesTheReportForTheAgentAndTheVerdictForThePerson() {
    GateRun run = GateRun.failed(new MavenOutput("[ERROR] report line\n[ERROR] Failed to execute goal a:b:1:quick "
        + "(default-cli) on project p: cerco RED in quick: 1 new finding(s) -> [Help 1]\n"));
    assertFalse(run.green());
    assertEquals("report line\ncerco RED in quick: 1 new finding(s)\n", run.report());
    assertEquals("cerco RED in quick: 1 new finding(s)", run.verdict());
  }
}
