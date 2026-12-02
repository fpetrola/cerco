package com.fpetrola.cerco.io;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/** A directory's own entries, sorted by name; none when there is no directory. A failure says "could not list ". */
public final class Directory {
  private final Path path;
  private final String name;

  public Directory(Path path, String name) {
    this.path = path;
    this.name = name;
  }

  public List<Path> entries() {
    if (!Files.isDirectory(path)) {
      return List.of();
    }
    return new Attempt("could not list " + name).get(() -> {
      try (Stream<Path> entries = Files.list(path)) {
        return entries.sorted().toList();
      }
    });
  }

  /** The entries whose name ends so: {@code .md}, {@code .owed}. */
  public List<Path> filesEndingIn(String suffix) {
    return entries().stream().filter(entry -> entry.getFileName().toString().endsWith(suffix)).toList();
  }
}
