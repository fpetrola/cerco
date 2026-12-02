package com.fpetrola.cerco.io;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * Keys and values in the properties format, in UTF-8: a comment, the time it was stored, then {@code key=value} lines
 * in the order {@link Properties#store} gives them. Failures say "could not read " or "could not write " and the name.
 */
public final class KeyValueFile {
  private final Path path;
  private final String name;

  public KeyValueFile(Path path, String name) {
    this.path = path;
    this.name = name;
  }

  /** What the file holds; nothing when there is no file. */
  public Map<String, String> read() {
    Map<String, String> values = new TreeMap<>();
    if (!Files.exists(path)) {
      return values;
    }
    Properties properties = new Properties();
    new Attempt("could not read " + name).run(() -> {
      try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
        properties.load(reader);
      }
    });
    properties.stringPropertyNames().forEach(key -> values.put(key, properties.getProperty(key)));
    return values;
  }

  public void write(String comment, Map<String, String> values) {
    Properties properties = new Properties();
    properties.putAll(values);
    new Attempt("could not write " + name).run(() -> {
      Files.createDirectories(path.getParent());
      try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
        properties.store(writer, comment);
      }
    });
  }
}
