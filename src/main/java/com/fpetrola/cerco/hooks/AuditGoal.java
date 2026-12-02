package com.fpetrola.cerco.hooks;

import com.fpetrola.cerco.json.JsonQuote;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * The audit at the end of a turn blocks while the agent has something to do. Coming back from a block with the
 * same red means it had nothing: then the session ends and the person sees the report, instead of a loop.
 */
final class AuditGoal implements HookGoal {
  private final MavenRun maven;
  private final LastStop last;
  private final PrintStream out;
  private final PrintStream err;

  AuditGoal(MavenRun maven, LastStop last, PrintStream out, PrintStream err) {
    this.maven = maven;
    this.last = last;
    this.out = out;
    this.err = err;
  }

  @Override
  public String name() {
    return "audit";
  }

  @Override
  public int answer(String input) {
    ByteArrayOutputStream report = new ByteArrayOutputStream();
    int code = maven.run(name(), input, new PrintStream(report, true, StandardCharsets.UTF_8));
    String text = report.toString(StandardCharsets.UTF_8);
    if (code == 0) {
      last.clear();
      return 0;
    }
    if (HookInput.parse(input).stopHookActive() && last.repeats(text)) {
      out.println("{\"systemMessage\":" + new JsonQuote("cerco is still red, with the same report the agent was "
          + "stopped with; it had nothing left to do, so the session ends here for a person to read it:\n" + text)
          .quoted() + "}");
      return 0;
    }
    last.blockedWith(text);
    err.print(text);
    return code;
  }
}
