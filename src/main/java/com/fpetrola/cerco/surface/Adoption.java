package com.fpetrola.cerco.surface;

import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;

/**
 * How a project that was never sealed adopts the seal: every module of the whole run that found it so is sealed as
 * it stands. Only that run holds one; any later run finds the project sealed, and a module without its file starts
 * empty, so a new module is new surface like any other.
 */
public final class Adoption {
  private final Path directory;

  Adoption(Path directory) {
    this.directory = directory;
  }

  /** Seals the module as it stands, unless it already has a seal. */
  public void adopt(ModulePath module, List<Member> offered) {
    SealStore store = new SealStore(directory, module);
    if (!store.covers()) {
      store.write(new TreeSet<>(offered.stream().map(Member::signature).toList()));
    }
  }
}
