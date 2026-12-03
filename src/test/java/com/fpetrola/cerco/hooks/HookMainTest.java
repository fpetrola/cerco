package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.json.JsonParser;
import com.fpetrola.cerco.json.JsonValue;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;

class HookMainTest {

  private record Run(int code, String out, String err) {
  }

  private Run run(String goal, String stdin) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code = new HookMain(List.of(goal), new ByteArrayInputStream(stdin.getBytes(StandardCharsets.UTF_8)),
        new PrintStream(out), new PrintStream(err), Map.of()).run();
    return new Run(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
  }

  @Test
  void guardDeniesWithTheJsonClaudeCodeExpects() {
    Run run = run("guard", "{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"rm -rf .cerco\"}}");
    assertEquals(0, run.code());
    assertTrue(run.out().contains("\"permissionDecision\":\"deny\""));
  }

  @Test
  void guardStaysSilentForAnOrdinaryCommand() {
    Run run = run("guard", "{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"ls\"}}");
    assertEquals(0, run.code());
    assertEquals("", run.out());
  }

  @Test
  void quickIgnoresEditsThatAreNotJava() {
    Run run = run("quick", "{\"tool_name\":\"Edit\",\"tool_input\":{\"file_path\":\"/x/README.md\"}}");
    assertEquals(0, run.code());
    assertEquals("", run.err());
  }

  @Test
  void unreadableInputLetsTheCallThrough() {
    Run run = run("guard", "{not json");
    assertEquals(0, run.code());
    assertTrue(run.err().contains("unreadable hook input"));
  }

  @Test
  void unknownGoalIsAnError() {
    assertEquals(1, run("dance", "").code());
  }

  private static final String SUMMARY = "cerco RED in reactor: waits for you: `mvn cerco:approve` (surface proposal); "
      + "method-length Runner.java:12 — details in target/cerco/reactor.txt";

  private static Path fakeMaven(Path root, String script) throws Exception {
    Path mvn = root.resolve("mvn");
    Files.writeString(mvn, "#!/bin/sh\ncat > /dev/null\n" + script);
    mvn.toFile().setExecutable(true);
    return mvn;
  }

  /** What Maven says under -q when the gate is red: the report, then its failure line with the summary. */
  private static String red(String report, String summary) {
    return "cat <<'EOF'\n[ERROR] " + report + "\n  src/main/java/A.java:12 40 lines in A.run()\n"
        + "[ERROR] Failed to execute goal com.github.fpetrola:cerco:0.35.0:audit (default-cli) on project p: "
        + summary + " -> [Help 1]\n[ERROR] \n"
        + "[ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.\nEOF\nexit 1\n";
  }

  private Run stop(Path root, String red, boolean active) throws Exception {
    Path mvn = fakeMaven(root, red(red, SUMMARY));
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code = new HookMain(List.of("audit", "--mvn", mvn.toString()), new ByteArrayInputStream(
        ("{\"hook_event_name\":\"Stop\",\"stop_hook_active\":" + active + "}").getBytes(StandardCharsets.UTF_8)),
        utf8(out), utf8(err), Map.of("CLAUDE_PROJECT_DIR", root.toString())).run();
    return new Run(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
  }

  private static PrintStream utf8(ByteArrayOutputStream bytes) {
    return new PrintStream(bytes, true, StandardCharsets.UTF_8);
  }

  private static void assertBlocks(Run run, String report) {
    assertEquals(0, run.code());
    assertEquals("", run.err());
    JsonValue reply = JsonParser.parse(run.out());
    assertEquals("block", reply.string("decision").orElseThrow());
    assertEquals(SUMMARY, reply.string("reason").orElseThrow());
    assertEquals("Stop", reply.string("hookSpecificOutput", "hookEventName").orElseThrow());
    String context = reply.string("hookSpecificOutput", "additionalContext").orElseThrow();
    assertTrue(context.startsWith(report + "\n  src/main/java/A.java:12"), context);
    assertTrue(context.endsWith(SUMMARY + "\n"), context);
  }

  @Test
  void theStopHookBlocksWhileTheRedChangesAndNotForTheSameRedAgain(@TempDir Path root) throws Exception {
    assertBlocks(stop(root, "cerco RED: 1 new finding(s) (12 ms)", false), "cerco RED: 1 new finding(s) (12 ms)");
    assertBlocks(stop(root, "cerco RED: 2 new finding(s) (15 ms)", true), "cerco RED: 2 new finding(s) (15 ms)");
    Run same = stop(root, "cerco RED: 2 new finding(s) (40 ms)", true);
    assertEquals(0, same.code());
    assertEquals("", same.err());
    assertEquals(1, same.out().strip().lines().count(), same.out());
    JsonValue notice = JsonParser.parse(same.out());
    assertEquals("cerco is still red with the report the agent was stopped with; the session ends here for a "
        + "person: " + SUMMARY, notice.string("systemMessage").orElseThrow());
    assertFalse(same.out().contains("A.java"), same.out());
    assertTrue(notice.member("decision").isEmpty());
    assertBlocks(stop(root, "cerco RED: 2 new finding(s) (9 ms)", false), "cerco RED: 2 new finding(s) (9 ms)");
  }

  @Test
  void noGoalIsAnErrorThatSaysTheUsage() {
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code = new HookMain(List.of(), new ByteArrayInputStream(new byte[0]), new PrintStream(new ByteArrayOutputStream()),
        new PrintStream(err), Map.of()).run();
    assertEquals(1, code);
    assertEquals("usage: HookMain guard|quick|audit [--mvn <path to mvn>]\n", err.toString(StandardCharsets.UTF_8));
  }

  @Test
  void unknownGoalSaysWhichOne() {
    assertEquals("cerco: unknown hook goal dance\n", run("dance", "").err());
  }

  private Run quick(Path root, String stdin) throws Exception {
    Path mvn = fakeMaven(root, "echo \"[ERROR] ran $*\"\necho '[ERROR] Failed to execute goal x:y:1:quick "
        + "(default-cli) on project p: cerco RED in quick: 1 new finding(s) -> [Help 1]'\nexit 1\n");
    return quick(mvn, root, stdin);
  }

  private Run quick(Path mvn, Path root, String stdin) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code = new HookMain(List.of("quick", "--mvn", mvn.toString()), new ByteArrayInputStream(
        stdin.getBytes(StandardCharsets.UTF_8)), utf8(out), utf8(err),
        Map.of("CLAUDE_PROJECT_DIR", root.toString())).run();
    return new Run(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
  }

  private static void assertTellsTheAgent(Run run) {
    assertEquals(0, run.code());
    assertEquals("", run.err());
    JsonValue reply = JsonParser.parse(run.out());
    assertEquals("cerco RED in quick: 1 new finding(s)", reply.string("systemMessage").orElseThrow());
    assertEquals("PostToolUse", reply.string("hookSpecificOutput", "hookEventName").orElseThrow());
    assertTrue(reply.member("decision").isEmpty());
  }

  @Test
  void quickRunsTheGateAfterAJavaEditAShellWriteOrNoInputAtAll(@TempDir Path root) throws Exception {
    Run java = quick(root, "{\"tool_name\":\"Edit\",\"tool_input\":{\"file_path\":\"/x/A.java\"}}");
    assertTellsTheAgent(java);
    String context = JsonParser.parse(java.out()).string("hookSpecificOutput", "additionalContext").orElseThrow();
    assertTrue(context.contains("ran -q -o -B -f " + root.resolve("pom.xml")), context);
    assertTrue(context.contains("com.github.fpetrola:cerco:quick"), context);
    assertTellsTheAgent(quick(root, "{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"sed -i s/a/b/ A.java\"}}"));
    assertTellsTheAgent(quick(root, ""));
    assertTellsTheAgent(quick(root, "{}"));
    // A Read that names a .java file runs the gate too, as it did before; only the installed matcher keeps Read out.
    assertTellsTheAgent(
        quick(root, "{\"tool_name\":\"Read\",\"tool_input\":{\"command\":\"rm x\",\"file_path\":\"/x/A.java\"}}"));
  }

  @Test
  void quickLetsReadingAndOtherFilesGo(@TempDir Path root) throws Exception {
    Run reading = quick(root, "{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"cat A.java\"}}");
    assertEquals(0, reading.code());
    assertEquals("", reading.err());
    assertEquals("", reading.out());
    assertEquals("", quick(root, "{\"tool_name\":\"Write\",\"tool_input\":{\"file_path\":\"/x/A.kt\"}}").out());
    assertEquals("", quick(root, "{\"tool_name\":\"Bash\",\"tool_input\":{\"file_path\":\"/x/A.java\"}}")
        .out());
  }

  @Test
  void aGreenQuickSaysNothing(@TempDir Path root) throws Exception {
    Run green = quick(fakeMaven(root, "exit 0\n"), root, "{}");
    assertEquals(0, green.code());
    assertEquals("", green.out());
    assertEquals("", green.err());
  }

  @Test
  void aReportTooLongForClaudeCodeIsCutWithAFooterThatNamesTheFile(@TempDir Path root) throws Exception {
    String report = IntStream.range(0, 400).mapToObj(i -> String.format("line %03d: %s", i, "x".repeat(39)))
        .collect(Collectors.joining("\n"));
    Files.writeString(root.resolve("report.txt"), report + "\n[ERROR] Failed to execute goal x:y:1:quick "
        + "(default-cli) on project p: " + SUMMARY + " -> [Help 1]\n");
    Run run = quick(fakeMaven(root, "cat '" + root.resolve("report.txt") + "'\nexit 1\n"), root, "{}");
    assertEquals(0, run.code());
    JsonValue reply = JsonParser.parse(run.out());
    String context = reply.string("hookSpecificOutput", "additionalContext").orElseThrow();
    assertTrue(context.length() < 10_000, () -> "length " + context.length());
    assertTrue(context.startsWith("line 000: "), context);
    assertTrue(context.contains("[cerco cut the report here: "), context);
    assertTrue(context.endsWith(SUMMARY), context);
    assertEquals(SUMMARY, reply.string("systemMessage").orElseThrow());
    assertFalse(reply.string("systemMessage").orElseThrow().contains("\n"));
  }

  @Test
  void theStopHookClearsWhatItKeptOnceGreen(@TempDir Path root) throws Exception {
    assertBlocks(stop(root, "cerco RED: 1 new finding(s)", false), "cerco RED: 1 new finding(s)");
    assertTrue(Files.isRegularFile(root.resolve("target/cerco/stop-report.txt")));
    Path mvn = root.resolve("mvn");
    Files.writeString(mvn, "#!/bin/sh\ncat > /dev/null\nexit 0\n");
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code = new HookMain(List.of("audit", "--mvn", mvn.toString()), new ByteArrayInputStream(new byte[0]),
        new PrintStream(new ByteArrayOutputStream()), new PrintStream(err), Map.of("CLAUDE_PROJECT_DIR", root.toString()))
        .run();
    assertEquals(0, code);
    assertTrue(Files.isRegularFile(root.resolve("mvn")));
    assertTrue(Files.notExists(root.resolve("target/cerco/stop-report.txt")));
  }

  @Test
  void whatTheHookPrintsIsUtf8WhateverTheLocale(@TempDir Path root) throws Exception {
    Path mvn = fakeMaven(root, red("cerco RED", SUMMARY));
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    new HookMain(List.of("audit", "--mvn", mvn.toString()), new ByteArrayInputStream(new byte[0]), bytes,
        utf8(new ByteArrayOutputStream()), Map.of("CLAUDE_PROJECT_DIR", root.toString())).run();
    String dash = new String(new byte[] {(byte) 0xE2, (byte) 0x80, (byte) 0x94}, StandardCharsets.ISO_8859_1);
    assertTrue(bytes.toString(StandardCharsets.ISO_8859_1).contains(dash), bytes.toString(StandardCharsets.UTF_8));
  }

  /** What Maven says under -q when the gate passes only because a person must sign: the marked line, exit 0. */
  private static String waits() {
    return "echo '[ERROR] " + "cerco hook notice: " + SUMMARY + "'\nexit 0\n";
  }

  private static void assertOnlyThePersonIsTold(Run run) {
    assertEquals(0, run.code());
    assertEquals("", run.err());
    assertEquals(1, run.out().strip().lines().count(), run.out());
    JsonValue reply = JsonParser.parse(run.out());
    assertEquals(SUMMARY, reply.string("systemMessage").orElseThrow());
    assertTrue(reply.member("decision").isEmpty());
    assertTrue(reply.member("hookSpecificOutput").isEmpty());
  }

  @Test
  void aQuickThatPassesForAPersonTellsThePersonTheLine(@TempDir Path root) throws Exception {
    assertOnlyThePersonIsTold(quick(fakeMaven(root, waits()), root, "{}"));
  }

  @Test
  void anAuditThatPassesForAPersonTellsThePersonTheLineAndForgetsTheLastStop(@TempDir Path root) throws Exception {
    assertBlocks(stop(root, "cerco RED: 1 new finding(s)", false), "cerco RED: 1 new finding(s)");
    Path mvn = fakeMaven(root, waits());
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code = new HookMain(List.of("audit", "--mvn", mvn.toString()), new ByteArrayInputStream(new byte[0]),
        utf8(out), utf8(err), Map.of("CLAUDE_PROJECT_DIR", root.toString())).run();
    assertOnlyThePersonIsTold(new Run(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8)));
    assertTrue(Files.notExists(root.resolve("target/cerco/stop-report.txt")));
  }
}
