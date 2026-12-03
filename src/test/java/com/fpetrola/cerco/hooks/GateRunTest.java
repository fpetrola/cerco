package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class GateRunTest {

  @Test
  void aPassedGateHasNothingToSay() {
    GateRun run = GateRun.passed(new MavenOutput(""));
    assertTrue(run.green());
    assertEquals("", run.report());
    assertEquals("", run.verdict());
    assertEquals(Optional.empty(), run.notice());
  }

  @Test
  void aGateThatPassesForAPersonCarriesTheLineAsANotice() {
    GateRun run = GateRun.passed(new MavenOutput("[WARNING] hidden\n[ERROR] " + MavenOutput.NOTICE
        + "cerco RED in reactor: waits for you — details in target/cerco/reactor.txt\n"));
    assertTrue(run.green());
    assertEquals("", run.report());
    assertEquals("cerco RED in reactor: waits for you — details in target/cerco/reactor.txt", run.verdict());
    assertEquals("{\"systemMessage\":\"cerco RED in reactor: waits for you — details in target/cerco/reactor.txt\"}",
        run.notice().orElseThrow().json());
  }

  @Test
  void aFailedGateIsNoNotice() {
    assertEquals(Optional.empty(), GateRun.failed(new MavenOutput("[ERROR] boom\n")).notice());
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
