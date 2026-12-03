package com.fpetrola.cerco.model;

import java.nio.file.Path;

/**
 * Where cerco keeps its files, all under .cerco: what only the gate and a person may write (the baseline, the
 * exemptions, the signature, the seal, the autopsies owed) in .cerco/sealed, the one place the guard protects; what the
 * agent writes (the autopsies, the surface proposal) beside it. And what a run leaves under target/cerco, which is no
 * record: the reports, the project as the last whole run learnt it, the red the last stop showed.
 */
public final class Layout {
  public static final String HOME = ".cerco";
  public static final String SEALED = HOME + "/sealed";
  private final Path root;

  public Layout(Path root) {
    this.root = root;
  }

  /** The root of the project all of this is under. */
  public Path root() {
    return root;
  }

  public Path guarded() {
    return root.resolve(SEALED);
  }

  public Path baseline() {
    return guarded().resolve("baseline");
  }

  /** The baseline's mark of a freeze, as git names it from the root. */
  public String frozenMark() {
    return SEALED + "/baseline/frozen";
  }

  public Path exemptions() {
    return guarded().resolve("exemptions.yaml");
  }

  public Path approved() {
    return guarded().resolve("approved");
  }

  public Path seal() {
    return guarded().resolve("surface");
  }

  public Path owed() {
    return guarded().resolve("autopsies");
  }

  public Path autopsies() {
    return root.resolve(HOME).resolve("autopsies");
  }

  public Path proposal() {
    return root.resolve(HOME).resolve("surface").resolve("pending").resolve("proposal.md");
  }

  /** What a run leaves behind it, never committed: target/cerco. */
  public Path target() {
    return root.resolve("target").resolve("cerco");
  }

  /** What the last whole run learnt about the project. */
  public Path recall() {
    return target().resolve("project.json");
  }

  /** The JSON report of a run with this label. */
  public Path report(String label) {
    return target().resolve(label + ".json");
  }

  /** The text report of a run with this label, as the console said it. */
  public Path text(String label) {
    return target().resolve(label + ".txt");
  }

  /** A path under the root as a message names it: from the root, with forward slashes on every system. */
  public String fromRoot(Path path) {
    Path relative = root.relativize(path);
    StringBuilder named = new StringBuilder();
    relative.forEach(part -> named.append(named.isEmpty() ? "" : "/").append(part));
    return named.toString();
  }

  /** The red report the Stop hook last blocked with. */
  public Path stopReport() {
    return target().resolve("stop-report.txt");
  }
}
