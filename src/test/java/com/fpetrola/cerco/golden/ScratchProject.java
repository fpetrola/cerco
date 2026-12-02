package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.engine.Engine;
import com.fpetrola.cerco.engine.FullScope;
import com.fpetrola.cerco.engine.PartialScope;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

/**
 * A project of one module written file by file into a directory, for the engine to run over on a fixed day; and
 * the classes it is written with, each with one method that switches, casts, or does neither.
 */
final class ScratchProject {
  private final Path root;
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-09T00:00:00Z"), ZoneOffset.UTC);

  ScratchProject(Path root) {
    this.root = root;
  }

  Path write(String name, String code) throws IOException {
    Path file = root.resolve(name);
    Files.createDirectories(file.getParent());
    Files.writeString(file, code);
    return file;
  }

  Path file(String name) {
    return root.resolve(name);
  }

  /** The workspace of a project at that version. */
  Workspace workspace(String version) {
    return new Workspace(new Layout(root), Settings.DEFAULTS, version, clock);
  }

  /** The engine of a project at that version. */
  Engine engine(String version) {
    return workspace(version).engine();
  }

  /** The whole project, its sources under src/main/java. */
  Scope whole() {
    List<SourceFile> files = new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(root.resolve("src/main/java")));
    return new FullScope("reactor", files, List.of());
  }

  /** A run over one file. */
  Scope only(String name) {
    return new PartialScope("quick", List.of(new SourceFile(root, root.resolve(name))));
  }

  /** A class of that package and name whose one method switches. */
  String switching(String pack, String type, String method) {
    return "package " + pack + ";\nclass " + type + " {\n  int " + method + "(int x) {\n"
        + "    switch (x) { default: return 1; }\n  }\n}\n";
  }

  /** A class whose one method only answers what it was given. */
  String clean(String type, String method) {
    return "package p;\nclass " + type + " {\n  int " + method + "(int x) {\n    return x;\n  }\n}\n";
  }

  /** A class whose one method casts. */
  String casting(String type, String method) {
    return "package p;\nclass " + type + " {\n  Object " + method + "(Object o) {\n    return (String) o;\n  }\n}\n";
  }

  /** A text that names the project's directory, naming it the same on every run. */
  String named(String text) {
    return text.replace(root.toString(), "<root>");
  }
}
