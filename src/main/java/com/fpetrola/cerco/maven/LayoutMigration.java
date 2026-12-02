package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.model.Layout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Moves a project kept the way versions before 0.34 kept it (.cerco/ all sealed, autopsies/ and surface/pending at
 * the root) to the current layout, contents untouched, so what was signed stays signed. Every goal does it first.
 */
final class LayoutMigration {
  private final Layout layout;

  LayoutMigration(Layout layout) {
    this.layout = layout;
  }

  void migrate() {
    Path root = layout.root();
    Path home = root.resolve(Layout.HOME);
    if (Files.isDirectory(layout.guarded()) || !Files.isDirectory(home)) {
      return;
    }
    new Attempt("cerco: could not move " + Layout.HOME + " to the 0.34 layout").run(() -> {
      Files.createDirectories(layout.guarded());
      for (String name : List.of("baseline", "exemptions.yaml", "approved", "surface", "autopsies")) {
        move(home.resolve(name), layout.guarded().resolve(name));
      }
      move(root.resolve("autopsies"), layout.autopsies());
      Path surface = root.resolve("surface");
      move(surface.resolve("pending"), layout.proposal().getParent());
      if (Files.isDirectory(surface)) {
        try (var left = Files.list(surface)) {
          if (left.findAny().isEmpty()) {
            Files.delete(surface);
          }
        }
      }
    });
  }

  private void move(Path from, Path to) throws IOException {
    if (Files.exists(from)) {
      Files.createDirectories(to.getParent());
      Files.move(from, to);
    }
  }
}
