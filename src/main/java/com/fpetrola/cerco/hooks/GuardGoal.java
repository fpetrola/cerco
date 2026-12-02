package com.fpetrola.cerco.hooks;

import java.io.PrintStream;

/** The PreToolUse answer, given in this JVM: silence lets the call through, the refusal goes out as JSON. */
final class GuardGoal implements HookGoal {
  private final PrintStream out;

  GuardGoal(PrintStream out) {
    this.out = out;
  }

  @Override
  public String name() {
    return "guard";
  }

  @Override
  public int answer(String input) {
    Decision decision = new Guard().decide(HookInput.parse(input));
    if (decision.denied()) {
      out.println(decision.toHookJson());
    }
    return 0;
  }
}
