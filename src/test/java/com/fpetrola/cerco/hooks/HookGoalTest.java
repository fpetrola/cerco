package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class HookGoalTest {

  @Test
  void eachGoalAnswersToTheNameTheInstalledHooksCallItBy() {
    PrintStream none = new PrintStream(new ByteArrayOutputStream());
    MavenRun maven = new MavenRun("mvn", Path.of("."));
    assertEquals("guard", new GuardGoal(none).name());
    assertEquals("quick", new QuickGoal(maven, none).name());
    assertEquals("audit", new AuditGoal(maven, new LastStop(Path.of("stop")), none, none).name());
  }

  @Test
  void theGuardSpeaksOnlyToRefuse() {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    GuardGoal guard = new GuardGoal(new PrintStream(out, true, StandardCharsets.UTF_8));
    assertEquals(0, guard.answer("{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"ls\"}}"));
    assertEquals("", out.toString(StandardCharsets.UTF_8));
    assertEquals(0, guard.answer("{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"rm -rf .cerco\"}}"));
    assertTrue(out.toString(StandardCharsets.UTF_8).startsWith("{\"hookSpecificOutput\""));
  }

  @Test
  void quickLeavesMavenAloneWhenNothingJavaChanged() {
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    QuickGoal quick = new QuickGoal(new MavenRun("/nonexistent/mvn", Path.of(".")), new PrintStream(err));
    assertEquals(0, quick.answer("{\"tool_name\":\"Edit\",\"tool_input\":{\"file_path\":\"/x/README.md\"}}"));
    assertEquals("", err.toString(StandardCharsets.UTF_8));
  }
}
