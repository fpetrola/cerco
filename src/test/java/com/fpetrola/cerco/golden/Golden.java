package com.fpetrola.cerco.golden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The goldens of the rules (F0): text compared byte for byte with a file under src/test/resources/golden. With
 * {@code -Dgolden.update=true} the file is rewritten instead; only when creating it, or on an approved decision to
 * change what a rule finds or says of itself.
 */
final class Golden {
  static final Path HOME = Path.of("src/test/resources/golden");
  private final Path dir;
  private final boolean update;

  Golden() {
    this(HOME, Boolean.getBoolean("golden.update"));
  }

  Golden(Path dir, boolean update) {
    this.dir = dir;
    this.update = update;
  }

  void assertMatches(String name, String actual) {
    Path file = dir.resolve(name);
    try {
      if (update) {
        Files.createDirectories(file.getParent());
        Files.writeString(file, actual, StandardCharsets.UTF_8);
        return;
      }
      assertTrue(Files.isRegularFile(file), "no golden " + file + ": create it with -Dgolden.update=true and read it");
      assertEquals(Files.readString(file, StandardCharsets.UTF_8), actual, "golden " + file);
    } catch (IOException e) {
      throw new UncheckedIOException("could not use the golden " + file, e);
    }
  }

  /** The golden as it stands. */
  String text(String name) {
    try {
      return Files.readString(dir.resolve(name), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("could not read the golden " + name, e);
    }
  }
}
