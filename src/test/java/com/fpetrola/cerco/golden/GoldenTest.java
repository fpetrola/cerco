package com.fpetrola.cerco.golden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.opentest4j.AssertionFailedError;

/** A golden compares byte for byte, and rewrites itself only when told to. */
class GoldenTest {

  @Test
  void aGoldenThatSaysTheSameTextPasses(@TempDir Path dir) throws IOException {
    Files.writeString(dir.resolve("a.txt"), "one\ttwo\n");
    new Golden(dir, false).assertMatches("a.txt", "one\ttwo\n");
  }

  @Test
  void aSingleByteOfDifferenceFails(@TempDir Path dir) throws IOException {
    Files.writeString(dir.resolve("a.txt"), "one\ttwo\n");
    assertThrows(AssertionFailedError.class, () -> new Golden(dir, false).assertMatches("a.txt", "one\ttwo"));
  }

  @Test
  void aMissingGoldenFailsUnlessUpdating(@TempDir Path dir) throws IOException {
    assertThrows(AssertionFailedError.class, () -> new Golden(dir, false).assertMatches("b/a.txt", "x"));
    new Golden(dir, true).assertMatches("b/a.txt", "x\n");
    assertEquals("x\n", Files.readString(dir.resolve("b/a.txt")));
  }
}
