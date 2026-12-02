package com.fpetrola.cerco.io;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * A text file in UTF-8, named the way its owner names it when something fails: "could not read " and "could not
 * write " followed by that name, "could not remove " when it cannot be deleted.
 */
public final class TextFile {
  private final Path path;
  private final String name;

  public TextFile(Path path, String name) {
    this.path = path;
    this.name = name;
  }

  private boolean exists() {
    return Files.exists(path);
  }

  /** The text, when the file exists. */
  public Optional<String> read() {
    return exists() ? Optional.of(text()) : Optional.empty();
  }

  /** The text, which has to be there. */
  public String text() {
    return new Attempt("could not read " + name).get(() -> Files.readString(path, StandardCharsets.UTF_8));
  }

  /** Writes the text whole, creating the directories it goes in. */
  public void write(CharSequence text) {
    new Attempt("could not write " + name).run(() -> {
      Files.createDirectories(path.getParent());
      Files.writeString(path, text, StandardCharsets.UTF_8);
    });
  }

  /** Writes the text, or deletes the file when there is none: an empty file is no file. */
  public void writeOrDelete(String text) {
    if (text.isEmpty()) {
      delete();
      return;
    }
    write(text);
  }

  public void delete() {
    new Attempt("could not remove " + name).run(() -> Files.deleteIfExists(path));
  }
}
