package com.fpetrola.cerco.io;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * A process run to its end: maybe fed some input, its standard output read whole, its exit code waited for. How it
 * is started (directory, environment, where its errors go) is the builder's; how a failure is said is the caller's.
 */
public final class Subprocess {
  private final ProcessBuilder builder;
  private final String unstarted;
  private final String interrupted;

  public Subprocess(ProcessBuilder builder, String unstarted, String interrupted) {
    this.builder = builder;
    this.unstarted = unstarted;
    this.interrupted = interrupted;
  }

  /** What the process said and how it ended. */
  public record Exit(int code, String output) {
  }

  /** Runs it with its input left alone. */
  public Exit run() {
    return ran(process -> {
    });
  }

  /** Runs it fed this input, then told the input is over. */
  public Exit run(String input) {
    return ran(process -> {
      try (OutputStream in = process.getOutputStream()) {
        in.write(input.getBytes(StandardCharsets.UTF_8));
      }
    });
  }

  private Exit ran(Feeding feeding) {
    return new Attempt(unstarted).get(() -> {
      Process process = builder.start();
      feeding.feed(process);
      String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
      return new Exit(waitFor(process), output);
    });
  }

  private int waitFor(Process process) {
    try {
      return process.waitFor();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(interrupted, e);
    }
  }

  /** What is written to the process before its output is read. */
  @FunctionalInterface
  private interface Feeding {
    void feed(Process process) throws IOException;
  }
}
