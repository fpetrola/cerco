package com.fpetrola.cerco.hooks;

import com.fpetrola.cerco.io.Subprocess;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;

/**
 * Maven running a gate goal of the project at the root, offline and quiet, fed the hook's input. A red gate comes
 * back as exit code 2 with the report on stderr, which is how a hook tells Claude Code to stop and show the agent why.
 */
public record MavenRun(String maven, Path root) {

  public int run(String goal, String stdin, PrintStream err) {
    List<String> command = List.of(maven, "-q", "-o", "-B", "-f", root.resolve("pom.xml").toString(),
        "-Dcerco.hook=true", "com.github.fpetrola:cerco:" + goal);
    ProcessBuilder builder = new ProcessBuilder(command).directory(root.toFile()).redirectErrorStream(true);
    builder.environment().put("MAVEN_OPTS", "-Xmx1g");
    Subprocess.Exit exit = new Subprocess(builder, "could not run Maven as " + maven,
        "interrupted while waiting for Maven").run(stdin);
    if (exit.code() == 0) {
      return 0;
    }
    err.print(new MavenOutput(exit.output()).forAgent());
    return 2;
  }
}
