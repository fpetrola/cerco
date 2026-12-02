package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.io.TextFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * Where one module's seal is kept: <module>.yaml, or the <module>.txt where versions before 0.23 kept it, read until
 * the next write turns it into YAML.
 */
final class SealStore {
  private final ModulePath module;
  private final Path yaml;
  private final Path legacy;

  SealStore(Path directory, ModulePath module) {
    this.module = module;
    this.yaml = directory.resolve(module.fileName() + ".yaml");
    this.legacy = directory.resolve(module.fileName() + ".txt");
  }

  /** Whether the module has a seal, empty or not. */
  boolean covers() {
    return Files.isRegularFile(yaml) || Files.isRegularFile(legacy);
  }

  /** Whether the seal is still kept as an earlier version kept it. */
  boolean stillLegacy() {
    return Files.isRegularFile(legacy);
  }

  /** What the module's seal holds; none when it has no seal. */
  Set<Signature> read() {
    return new SealFile(Files.isRegularFile(yaml) ? yaml : legacy).signatures();
  }

  /** Keeps these signatures as the module's seal, in YAML, and leaves no earlier seal behind. */
  void write(Set<Signature> signatures) {
    new SealFile(yaml).write(module, signatures);
    new TextFile(legacy, legacy.toString()).delete();
  }
}
