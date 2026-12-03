package com.fpetrola.cerco.hooks;

/**
 * What one run of a gate goal under Maven said: whether it passed, the report the agent should read whole, and the
 * verdict in one line for the person. What to answer Claude Code with is each hook goal's to decide.
 */
public record GateRun(boolean green, String report, String verdict) {

  public static GateRun passed() {
    return new GateRun(true, "", "");
  }

  public static GateRun failed(MavenOutput output) {
    return new GateRun(false, output.forAgent(), output.verdict());
  }
}
