package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.project.Location;

/**
 * A module of the project by its path, what comes before its source root; the project itself, a project of one
 * module, is the root. How a person reads its name, and what its seal file is called, are said only here.
 */
public record ModulePath(String path) implements Comparable<ModulePath> {
  /** The project itself: its sources sit right under the root. */
  public static final ModulePath ROOT = new ModulePath("");
  private static final String SHOWN_ROOT = "the project";

  /** The module a source file belongs to, by its path from the project root. */
  public static ModulePath ofFile(String file) {
    return new ModulePath(new Location(file).module());
  }

  /** The module a person reads by this name, as {@link #shown()} writes it. */
  static ModulePath fromShown(String shown) {
    return shown.equals(SHOWN_ROOT) ? ROOT : new ModulePath(shown);
  }

  /** Its name for a person: its path, or "the project". */
  public String shown() {
    return path.isEmpty() ? SHOWN_ROOT : path;
  }

  /** The name of its seal file, without extension: its path with dots, or _root. */
  String fileName() {
    return path.isEmpty() ? "_root" : path.replace('/', '.');
  }

  @Override
  public int compareTo(ModulePath other) {
    return path.compareTo(other.path);
  }
}
