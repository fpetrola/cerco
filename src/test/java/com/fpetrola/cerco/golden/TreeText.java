package com.fpetrola.cerco.golden;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * A directory as one text: every file under it, by its path relative to the root of the project and in that order,
 * then its content exactly. The one thing that is not the same from run to run, the time Properties stamps into the
 * approval it stores, is replaced by a placeholder.
 */
final class TreeText {
  private final Path root;
  private final Path dir;

  TreeText(Path root, Path dir) {
    this.root = root;
    this.dir = dir;
  }

  /** The tree of .cerco under that root. */
  TreeText(Path root) {
    this(root, root.resolve(".cerco"));
  }

  String text() {
    if (!Files.isDirectory(dir)) {
      return "(no " + named(dir) + ")\n";
    }
    StringBuilder out = new StringBuilder();
    for (Path file : files()) {
      String content = read(file);
      out.append("=== ").append(named(file)).append('\n').append(stamped(file, content));
      if (!content.isEmpty() && !content.endsWith("\n")) {
        out.append("\n\\ no newline at end of file\n");
      }
    }
    return out.length() == 0 ? "(empty " + named(dir) + ")\n" : out.toString();
  }

  private List<Path> files() {
    try (Stream<Path> paths = Files.walk(dir)) {
      return paths.filter(Files::isRegularFile).sorted((one, other) -> named(one).compareTo(named(other))).toList();
    } catch (IOException e) {
      throw new UncheckedIOException("could not walk " + dir, e);
    }
  }

  private String stamped(Path file, String content) {
    return file.getFileName().toString().equals("approved")
        ? content.replaceAll("(?m)^#(Mon|Tue|Wed|Thu|Fri|Sat|Sun) .*$", "#<stored at>") : content;
  }

  private String named(Path path) {
    return root.relativize(path).toString().replace('\\', '/');
  }

  private String read(Path file) {
    try {
      return Files.readString(file, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("could not read " + file, e);
    }
  }
}
