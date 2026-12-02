package com.fpetrola.cerco.hooks;

import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.io.TextFile;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The red report the Stop hook last blocked with, kept under target/cerco. When the agent comes back from that block
 * with the very same red, it had nothing left to do there: blocking again would only loop, so the session ends and
 * a person reads the report. A red that changed is progress, and blocks again.
 */
public record LastStop(Path file) {

  /** Whether this report is the one the last block showed, timings aside. */
  public boolean repeats(String report) {
    return Files.isRegularFile(file) && same(kept().text(), report);
  }

  public void blockedWith(String report) {
    kept().write(report);
  }

  public void clear() {
    new Attempt("could not delete " + file).run(() -> Files.deleteIfExists(file));
  }

  private TextFile kept() {
    return new TextFile(file, file.toString());
  }

  private boolean same(String before, String now) {
    return before.replaceAll("\\d+ ms", "").equals(now.replaceAll("\\d+ ms", ""));
  }
}
