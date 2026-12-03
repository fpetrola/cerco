package com.fpetrola.cerco.hooks;

import java.util.Optional;

/**
 * What one run of a gate goal under Maven said: whether it passed, the report the agent should read whole, and the
 * verdict in one line for the person. A gate that passed has no report; its verdict is empty, or the line it marked
 * for the person when it passed only because what is red waits for them. What to answer Claude Code with is each hook
 * goal's to decide.
 */
public record GateRun(boolean green, String report, String verdict) {

  public static GateRun passed(MavenOutput output) {
    return new GateRun(true, "", output.notice());
  }

  public static GateRun failed(MavenOutput output) {
    return new GateRun(false, output.forAgent(), output.verdict());
  }

  /** For a gate that passed with a line for the person, that line alone: no block, nothing for the agent. */
  public Optional<HookReply> notice() {
    return green && !verdict.isEmpty() ? Optional.of(HookReply.notice(verdict)) : Optional.empty();
  }
}
