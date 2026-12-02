package com.fpetrola.cerco.hooks;

import java.io.PrintStream;

/**
 * After an edit of a .java file, or after a shell command that wrote something (a heredoc, an interpreter, an
 * in-place sed): the files git sees as changed are then the scope, so the gate sees what the editor did not.
 */
final class QuickGoal implements HookGoal {
  private final MavenRun maven;
  private final PrintStream err;

  QuickGoal(MavenRun maven, PrintStream err) {
    this.maven = maven;
    this.err = err;
  }

  @Override
  public String name() {
    return "quick";
  }

  @Override
  public int answer(String input) {
    return HookInput.parse(input).use().mayChangeJava() ? maven.run(name(), input, err) : 0;
  }
}
