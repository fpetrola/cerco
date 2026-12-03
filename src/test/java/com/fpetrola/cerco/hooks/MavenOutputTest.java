package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MavenOutputTest {
  private static final String SUMMARY = "cerco RED in quick: 3 new finding(s) in 2 file(s) (method-length, "
      + "plural-name) — full report in target/cerco/quick.txt";

  @Test
  void aBrokenPluginStillSaysWhatBroke() {
    String raw = """
        [ERROR] Failed to execute goal com.fpetrola:cerco-maven-plugin:0.4.0:quick (default-cli) on project oozx: \
        Execution default-cli of goal quick failed: could not open the git repository -> [Help 1]
        [ERROR]\s
        [ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
        [ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/PluginExecutionException
        """;
    assertEquals("Execution default-cli of goal quick failed: could not open the git repository\n",
        new MavenOutput(raw).forAgent());
    assertEquals("Execution default-cli of goal quick failed: could not open the git repository",
        new MavenOutput(raw).verdict());
  }

  @Test
  void aRedGateGivesTheWholeReportToTheAgentAndItsSummaryAsTheVerdict() {
    String raw = "[ERROR] cerco RED in quick: 3 new finding(s)\n"
        + "\n"
        + "method-length (2)\n"
        + "  src/main/java/A.java:12 40 lines in A.run()\n"
        + "plural-name (1)\n"
        + "  src/main/java/B.java:3 Items\n"
        + "[ERROR] Failed to execute goal com.github.fpetrola:cerco:0.35.0:quick (default-cli) on project demo: "
        + SUMMARY + " -> [Help 1]\n"
        + "[ERROR] \n"
        + "[ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.\n"
        + "[ERROR] Re-run Maven using the -X switch to enable full debug logging.\n"
        + "[ERROR] \n"
        + "[ERROR] For more information about the errors and possible solutions, please read the following articles:\n"
        + "[ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/MojoFailureException\n";
    MavenOutput output = new MavenOutput(raw);
    assertEquals(SUMMARY, output.verdict());
    assertEquals("cerco RED in quick: 3 new finding(s)\n\nmethod-length (2)\n"
        + "  src/main/java/A.java:12 40 lines in A.run()\nplural-name (1)\n  src/main/java/B.java:3 Items\n"
        + SUMMARY + "\n", output.forAgent());
  }

  @Test
  void withoutMavensFailureLineTheVerdictIsTheLastThingSaid() {
    String raw = "Error: Could not create the Java Virtual Machine.\n"
        + "Error: A fatal exception has occurred. Program will exit.\n\n  \n";
    assertEquals("Error: A fatal exception has occurred. Program will exit.", new MavenOutput(raw).verdict());
  }

  @Test
  void theReactorsResumeAdviceIsBoilerplateToo() {
    String raw = "[ERROR] cerco RED in reactor: 1 new finding(s)\n"
        + "[ERROR] Failed to execute goal com.github.fpetrola:cerco:0.35.0:audit (default-cli) on project core: "
        + SUMMARY + " -> [Help 1]\n"
        + "[ERROR] \n"
        + "[ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.\n"
        + "[ERROR] \n"
        + "[ERROR] After correcting the problems, you can resume the build with the command\n"
        + "[ERROR]   mvn <args> -rf :cerco-core\n";
    assertEquals("cerco RED in reactor: 1 new finding(s)\n" + SUMMARY + "\n", new MavenOutput(raw).forAgent());
    assertEquals(SUMMARY, new MavenOutput(raw).verdict());
  }

  @Test
  void aFailureMessageOfSeveralLinesGivesItsFirstLineAsTheVerdict() {
    String raw = "[ERROR] Failed to execute goal com.github.fpetrola:cerco:0.35.0:quick (default-cli) on project demo: "
        + "cerco could not read the baseline\n"
        + "[ERROR] .cerco/baseline.json: unexpected end of input\n"
        + "[ERROR] -> [Help 1]\n";
    MavenOutput output = new MavenOutput(raw);
    assertEquals("cerco could not read the baseline", output.verdict());
    assertEquals("cerco could not read the baseline\n.cerco/baseline.json: unexpected end of input\n",
        output.forAgent());
  }

  @Test
  void aMarkedLineIsTheNoticeOfAGateThatPassed() {
    assertEquals("cerco RED in quick: waits for you", new MavenOutput("[WARNING] a report\n[ERROR] " + MavenOutput.NOTICE
        + "cerco RED in quick: waits for you\n").notice());
    assertEquals("", new MavenOutput("[INFO] cerco GREEN\n").notice());
  }
}
