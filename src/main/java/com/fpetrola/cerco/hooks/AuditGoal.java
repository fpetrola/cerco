package com.fpetrola.cerco.hooks;

import java.io.PrintStream;

/**
 * The audit at the end of a turn blocks while the agent has something to do: the verdict line as the reason, the
 * report (cut to fit) as the agent's context. Coming back from a block with the same red, the whole report compared,
 * means it had nothing: then the session ends with the verdict line for the person, instead of a loop. A gate that
 * passes though red, because only a person can clear it, ends the turn with its line for that person alone.
 */
final class AuditGoal implements HookGoal {
  private static final String STILL_RED =
      "cerco is still red with the report the agent was stopped with; the session ends here for a person: ";
  private final MavenRun maven;
  private final LastStop last;
  private final PrintStream out;

  AuditGoal(MavenRun maven, LastStop last, PrintStream out) {
    this.maven = maven;
    this.last = last;
    this.out = out;
  }

  @Override
  public String name() {
    return "audit";
  }

  @Override
  public int answer(String input) {
    GateRun run = maven.run(name(), input);
    if (run.green()) {
      last.clear();
      run.notice().ifPresent(notice -> out.println(notice.json()));
      return 0;
    }
    out.println(reply(run, HookInput.parse(input).stopHookActive()).json());
    return 0;
  }

  private HookReply reply(GateRun run, boolean comingBack) {
    if (comingBack && last.repeats(run.report())) {
      return HookReply.notice(STILL_RED + run.verdict());
    }
    last.blockedWith(run.report());
    return HookReply.blockingStop(run.verdict(), new Excerpt(run.report(), run.verdict(), Excerpt.LIMIT).text());
  }
}
