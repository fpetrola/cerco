package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Which frozen entries stay in the baseline for a run: all of them for a few files, the scope's for a whole run. */
class RetentionTest {
  private static final String HERE = "src/main/java/p/A.java|p.A|switch";
  private static final String GONE = "src/main/java/p/Gone.java|p.Gone|switch";

  @Test
  void aRunOverAFewFilesKeepsEveryEntryAndOnlyWhatLeftTheDiskDeparted(@TempDir Path root) throws IOException {
    Files.createDirectories(root.resolve("src/main/java/p"));
    Files.writeString(root.resolve("src/main/java/p/A.java"), "class A {}");
    Retention some = new Retention(Set.of("src/main/java/p/A.java"), false, (rule, file) -> true, root);
    assertTrue(some.entry("no-switch", GONE));
    assertFalse(some.gone(GONE));
    assertTrue(some.departed(GONE));
    assertFalse(some.departed(HERE));
  }

  @Test
  void aWholeRunKeepsTheScopeLessWhatAnExemptionOfTheRuleReleases(@TempDir Path root) {
    Retention all = new Retention(Set.of("src/main/java/p/A.java"), true,
        (rule, file) -> rule.equals("no-cast"), root);
    assertTrue(all.entry("no-switch", HERE));
    assertFalse(all.entry("no-cast", HERE));
    assertFalse(all.entry("no-switch", GONE));
    assertTrue(all.gone(GONE));
    assertTrue(all.departed(GONE));
    assertFalse(all.departed(HERE));
  }
}
