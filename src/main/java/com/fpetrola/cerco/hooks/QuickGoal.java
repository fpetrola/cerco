package com.fpetrola.cerco.hooks;

import java.io.PrintStream;

/**
 * After an edit of a .java file, or after a shell command that wrote something (a heredoc, an interpreter, an
 * in-place sed): the files git sees as changed are then the scope, so the gate sees what the editor did not. A red
 * answers in JSON, exiting 0: the verdict line for the person, the report (cut to fit) for the agent. A gate that
 * passes though red, because only a person can clear it, answers that person alone with its line.
 */
final class QuickGoal implements HookGoal {
  private final MavenRun maven;
  private final PrintStream out;

  QuickGoal(MavenRun maven, PrintStream out) {
    this.maven = maven;
    this.out = out;
  }

  @Override
  public String name() {
    return "quick";
  }

  @Override
  public int answer(String input) {
    if (!HookInput.parse(input).use().mayChangeJava()) {
      return 0;
    }
    GateRun run = maven.run(name(), input);
    run.notice().ifPresent(notice -> out.println(notice.json()));
    if (!run.green()) {
      String context = new Excerpt(run.report(), run.verdict(), Excerpt.LIMIT).text();
      out.println(HookReply.afterTool(run.verdict(), context).json());
    }
    return 0;
  }
}
