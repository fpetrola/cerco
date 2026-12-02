package com.fpetrola.cerco.hooks;

import com.fpetrola.cerco.io.StdinText;
import com.fpetrola.cerco.io.Terminal;
import com.fpetrola.cerco.json.JsonException;
import com.fpetrola.cerco.model.Layout;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * The entry point Claude Code's hooks call: {@code guard} answers a PreToolUse in this JVM, {@code quick} and
 * {@code audit} hand the input to Maven and turn a red gate into the exit code that blocks; the audit at the end of
 * a turn blocks only while the red changes.
 */
public final class HookMain {
  private final List<String> args;
  private final InputStream in;
  private final PrintStream out;
  private final PrintStream err;
  private final Map<String, String> env;

  public HookMain(List<String> args, InputStream in, PrintStream out, PrintStream err, Map<String, String> env) {
    this.args = args;
    this.in = in;
    this.out = out;
    this.err = err;
    this.env = env;
  }

  public static void main(String[] args) {
    System.exit(new HookMain(List.of(args), System.in, System.out, System.err, System.getenv()).run());
  }

  public int run() {
    if (args.isEmpty()) {
      err.println("usage: HookMain guard|quick|audit [--mvn <path to mvn>]");
      return 1;
    }
    String input = new Terminal().interactive() ? "" : new StdinText(in).text();
    String wanted = args.get(0);
    return goals().stream().filter(goal -> goal.name().equals(wanted)).findFirst()
        .map(goal -> answered(goal, input)).orElseGet(() -> unknown(wanted));
  }

  private List<HookGoal> goals() {
    MavenRun maven = new MavenRun(mavenPath(), root());
    return List.of(new GuardGoal(out), new QuickGoal(maven, err),
        new AuditGoal(maven, new LastStop(new Layout(root()).stopReport()), out, err));
  }

  private int answered(HookGoal goal, String input) {
    try {
      return goal.answer(input);
    } catch (JsonException e) {
      err.println("cerco: unreadable hook input, letting the call through: " + e.getMessage());
      return 0;
    }
  }

  private int unknown(String goal) {
    err.println("cerco: unknown hook goal " + goal);
    return 1;
  }

  private String mavenPath() {
    int at = args.indexOf("--mvn");
    return at >= 0 && at + 1 < args.size() ? args.get(at + 1) : "mvn";
  }

  private Path root() {
    return Path.of(env.getOrDefault("CLAUDE_PROJECT_DIR", System.getProperty("user.dir")));
  }
}
