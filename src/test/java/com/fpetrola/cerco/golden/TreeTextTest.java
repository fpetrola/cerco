package com.fpetrola.cerco.golden;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A directory as one text: what the F1 goldens compare of .cerco. */
class TreeTextTest {

  @Test
  void aTreeIsItsFilesInPathOrderWithTheApprovalStampReplaced(@TempDir Path root) throws IOException {
    Files.createDirectories(root.resolve(".cerco/sealed/baseline"));
    Files.writeString(root.resolve(".cerco/sealed/baseline/frozen"), "2026-11-09\n");
    Files.writeString(root.resolve(".cerco/sealed/approved"), "#comment\n#Tue Dec 02 10:00:00 ART 2026\nby=x\n");
    Files.writeString(root.resolve(".cerco/a.md"), "no end");
    assertEquals("=== .cerco/a.md\nno end\n\\ no newline at end of file\n"
        + "=== .cerco/sealed/approved\n#comment\n#<stored at>\nby=x\n"
        + "=== .cerco/sealed/baseline/frozen\n2026-11-09\n", new TreeText(root).text());
    assertEquals("(no .cerco/none)\n", new TreeText(root, root.resolve(".cerco/none")).text());
  }
}
