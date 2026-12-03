package com.fpetrola.cerco.hooks;

import com.fpetrola.cerco.io.Subprocess;
import java.nio.file.Path;
import java.util.List;

/**
 * Maven running a gate goal of the project at the root, offline and quiet, fed the hook's input. What comes back is
 * the {@link GateRun}: green when Maven exits 0, otherwise its output read as the report and the verdict.
 */
public record MavenRun(String maven, Path root) {

  public GateRun run(String goal, String stdin) {
    List<String> command = List.of(maven, "-q", "-o", "-B", "-f", root.resolve("pom.xml").toString(),
        "-Dcerco.hook=true", "com.github.fpetrola:cerco:" + goal);
    ProcessBuilder builder = new ProcessBuilder(command).directory(root.toFile()).redirectErrorStream(true);
    builder.environment().put("MAVEN_OPTS", new MavenOptions(builder.environment().get("MAVEN_OPTS")).text());
    Subprocess.Exit exit = new Subprocess(builder, "could not run Maven as " + maven,
        "interrupted while waiting for Maven").run(stdin);
    return exit.code() == 0 ? GateRun.passed() : GateRun.failed(new MavenOutput(exit.output()));
  }
}
