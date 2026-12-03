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
}
