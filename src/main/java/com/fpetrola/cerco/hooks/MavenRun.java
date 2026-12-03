package com.fpetrola.cerco.hooks;

import com.fpetrola.cerco.io.Subprocess;
import java.nio.file.Path;

/**
 * Maven running a gate goal of the project at the root, offline and quiet, fed the hook's input. What comes back is
 * the {@link GateRun}: green when Maven exits 0 (with the line it marked for the person, if any), otherwise its output
 * read as the report and the verdict.
 */
public record MavenRun(String maven, Path root) {
  /**
   * Maven's JVM options, fixed: a heap for the gate and UTF-8 on its stdout and stderr, which is what the hook decodes
   * them as. Never the inherited ones: a debugger agent waiting to attach, a taken port or {@code -Dcerco.skip} there
   * would hang, break or bypass the gate.
   */
  static final String OPTIONS = "-Xmx1g -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8";

  public GateRun run(String goal, String stdin) {
    Subprocess.Exit exit = new Subprocess(launching(new ProcessBuilder(), goal), "could not run Maven as " + maven,
        "interrupted while waiting for Maven").run(stdin);
    MavenOutput output = new MavenOutput(exit.output());
    return exit.code() == 0 ? GateRun.passed(output) : GateRun.failed(output);
  }

  /** The builder set up to run the goal: its command, the root as directory, errors joined, and Maven's options. */
  ProcessBuilder launching(ProcessBuilder builder, String goal) {
    builder.command(maven, "-q", "-o", "-B", "-f", root.resolve("pom.xml").toString(), "-Dcerco.hook=true",
        "com.github.fpetrola:cerco:" + goal).directory(root.toFile()).redirectErrorStream(true);
    builder.environment().put("MAVEN_OPTS", OPTIONS);
    return builder;
  }
}
