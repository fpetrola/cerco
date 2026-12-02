package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.io.TextFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * What left the seal since the last signature, dropped.txt beside the seals: one `module: signature` line each,
 * sorted, for the next signature to list. A signature closes it.
 */
final class DroppedLog {
  private static final String NAME = "dropped.txt";
  private final Path file;

  DroppedLog(Path directory) {
    this.file = directory.resolve(NAME);
  }

  /** Whether that file of the seal's directory is this log, not the seal of a module. */
  boolean isKeptIn(Path other) {
    return other.getFileName().toString().equals(NAME);
  }

  List<String> entries() {
    return List.copyOf(lines());
  }

  /** Notes that these signatures left the module's seal. */
  void add(ModulePath module, List<Signature> dropped) {
    Set<String> log = lines();
    dropped.forEach(signature -> log.add(module.path() + ": " + signature.text()));
    keptIn().write(log.stream().map(line -> line + System.lineSeparator()).collect(Collectors.joining()));
  }

  /** Whether this signature left some module's seal. */
  boolean had(Signature signature) {
    return lines().stream().anyMatch(gone -> gone.endsWith(": " + signature.text()));
  }

  void clear() {
    new Attempt("could not clear " + file).run(() -> Files.deleteIfExists(file));
  }

  private Set<String> lines() {
    if (!Files.isRegularFile(file)) {
      return new TreeSet<>();
    }
    return keptIn().text().lines().filter(line -> !line.isBlank()).collect(Collectors.toCollection(TreeSet::new));
  }

  private TextFile keptIn() {
    return new TextFile(file, "the seal " + file);
  }
}
