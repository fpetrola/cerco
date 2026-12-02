package com.fpetrola.cerco.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TextFileTest {
  @TempDir
  Path dir;

  @Test
  void writesCreatingItsDirectoriesAndReadsBack() throws IOException {
    TextFile file = new TextFile(dir.resolve("a/b/c.txt"), "the file c");
    assertFalse(Files.exists(dir.resolve("a/b/c.txt")));
    assertEquals(Optional.empty(), file.read());
    file.write("one\ntwo\n");
    assertTrue(Files.exists(dir.resolve("a/b/c.txt")));
    assertEquals("one\ntwo\n", Files.readString(dir.resolve("a/b/c.txt")));
    assertEquals(Optional.of("one\ntwo\n"), file.read());
    assertEquals("one\ntwo\n", file.text());
  }

  @Test
  void anEmptyTextDeletesTheFileInsteadOfWritingIt() {
    TextFile file = new TextFile(dir.resolve("kept"), "the kept file");
    file.writeOrDelete("something\n");
    assertTrue(Files.exists(dir.resolve("kept")));
    file.writeOrDelete("");
    assertFalse(Files.exists(dir.resolve("kept")));
    file.writeOrDelete("");
    assertFalse(Files.exists(dir.resolve("kept")));
  }

  @Test
  void deletesWhatIsThereAndNothingElse() {
    TextFile file = new TextFile(dir.resolve("gone"), "the gone file");
    file.delete();
    file.write("x");
    file.delete();
    assertFalse(Files.exists(dir.resolve("gone")));
  }

  @Test
  void failuresSayWhatTheCallerCallsTheFile() {
    Path missing = dir.resolve("nothing-here");
    UncheckedIOException read = assertThrows(UncheckedIOException.class,
        () -> new TextFile(missing, "the baseline file " + missing).text());
    assertEquals("could not read the baseline file " + missing, read.getMessage());
    Path under = dir.resolve("plain");
    new TextFile(under, "plain").write("a file, not a directory");
    UncheckedIOException write = assertThrows(UncheckedIOException.class,
        () -> new TextFile(under.resolve("child"), "the seal child").write("x"));
    assertEquals("could not write the seal child", write.getMessage());
  }
}
