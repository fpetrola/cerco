package com.fpetrola.cerco.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DirectoryTest {
  @TempDir
  Path dir;

  @Test
  void theFilesWithAnEndingSortedByName() throws IOException {
    Files.writeString(dir.resolve("b.md"), "");
    Files.writeString(dir.resolve("a.md"), "");
    Files.writeString(dir.resolve("c.owed"), "");
    Files.createDirectories(dir.resolve("pending.md"));
    Directory directory = new Directory(dir, "the autopsies in " + dir);
    assertEquals(List.of(dir.resolve("a.md"), dir.resolve("b.md"), dir.resolve("pending.md")),
        directory.filesEndingIn(".md"));
    assertEquals(List.of(dir.resolve("a.md"), dir.resolve("b.md"), dir.resolve("c.owed"), dir.resolve("pending.md")),
        directory.entries());
  }

  @Test
  void noDirectoryHoldsNothing() {
    assertEquals(List.of(), new Directory(dir.resolve("absent"), "absent").filesEndingIn(".md"));
    assertEquals(List.of(), new Directory(dir.resolve("absent"), "absent").entries());
  }

  @Test
  void aFileWhereTheDirectoryShouldBeIsNoDirectory() throws IOException {
    Files.writeString(dir.resolve("plain"), "");
    assertEquals(List.of(), new Directory(dir.resolve("plain"), "plain").entries());
  }

  @Test
  void anUnlistableDirectoryIsSaidAsTheCallerNamesIt() throws IOException {
    Path locked = Files.createDirectories(dir.resolve("locked"));
    if (!locked.toFile().setReadable(false) || Files.isReadable(locked)) {
      return;
    }
    try {
      UncheckedIOException thrown = assertThrows(UncheckedIOException.class,
          () -> new Directory(locked, "the seal " + locked).entries());
      assertEquals("could not list the seal " + locked, thrown.getMessage());
    } finally {
      locked.toFile().setReadable(true);
    }
  }
}
