package com.fpetrola.cerco.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.model.Layout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What a run leaves under target/cerco: the JSON report and the text the console said, both by label. */
class ReportFilesTest {
  private final Outcome quick = new Outcome("quick", 1, List.of(), List.of(), 0, 0, List.of(), List.of(), List.of(),
      7, List.of(), List.of());

  @Test
  void theTextAndTheJsonAreWrittenByLabel(@TempDir Path root) throws IOException {
    new ReportFiles(new Layout(root)).write(quick, "cerco GREEN: said\nand more\n");
    assertEquals("cerco GREEN: said\nand more\n", Files.readString(root.resolve("target/cerco/quick.txt")));
    assertTrue(Files.readString(root.resolve("target/cerco/quick.json")).contains("\"label\" : \"quick\""));
  }

  @Test
  void theTextIsNamedFromTheRoot(@TempDir Path root) {
    assertEquals("target/cerco/quick.txt", new ReportFiles(new Layout(root)).where("quick"));
  }
}
