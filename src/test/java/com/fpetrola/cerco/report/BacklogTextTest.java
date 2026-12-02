package com.fpetrola.cerco.report;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.autopsy.Catalog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What `mvn cerco:autopsies` prints, as AutopsiesMojo printed it before it delegated here. */
class BacklogTextTest {
  private static final String CLOSING = "\n\nEach one is a cause found while fixing a finding. A rule asked for by "
      + "unrelated fixes is the gate's next rule.\n";

  private void file(Path dir, String id, String candidate) throws IOException {
    Files.createDirectories(dir);
    Files.writeString(dir.resolve(id + ".md"), "# Autopsy " + id + "\n\n## Candidate rule\n\n" + candidate + "\n");
  }

  @Test
  void noAutopsyFiledSaysSo(@TempDir Path root) {
    assertEquals("cerco autopsies: 0 filed in .cerco/autopsies/\n" + CLOSING,
        new BacklogText().render(new Catalog(root.resolve(".cerco/autopsies"))));
  }

  @Test
  void theRulesAskedForComeMostAskedFirst(@TempDir Path root) throws IOException {
    Path dir = root.resolve(".cerco/autopsies");
    file(dir, "2026-11-01-a", "rule: kind-without-type");
    file(dir, "2026-11-02-b", "rule: kind-without-type");
    file(dir, "2026-11-03-c", "rule: alone-rule");
    assertEquals("cerco autopsies: 3 filed in .cerco/autopsies/\n"
        + "\nkind-without-type  asked by 2: 2026-11-01-a, 2026-11-02-b"
        + "\nalone-rule  asked by 1: 2026-11-03-c" + CLOSING, new BacklogText().render(new Catalog(dir)));
  }
}
