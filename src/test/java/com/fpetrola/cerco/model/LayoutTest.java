package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Where a run leaves its reports, and how a message names them: from the root, with forward slashes. */
class LayoutTest {
  private final Path root = Path.of("/work/project");
  private final Layout layout = new Layout(root);

  @Test
  void theTextReportSitsBesideTheJsonOne() {
    assertEquals(root.resolve("target").resolve("cerco").resolve("quick.txt"), layout.text("quick"));
    assertEquals(layout.report("quick").resolveSibling("quick.txt"), layout.text("quick"));
  }

  @Test
  void aPathIsNamedFromTheRootWithForwardSlashes() {
    assertEquals("target/cerco/quick.txt", layout.fromRoot(layout.text("quick")));
    assertEquals("target/cerco/module m2.txt", layout.fromRoot(layout.text("module m2")));
  }
}
