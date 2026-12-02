package com.fpetrola.cerco.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KeyValueFileTest {
  @TempDir
  Path dir;

  @Test
  void writesKeysInOrderUnderACommentAndReadsThemBack() throws IOException {
    Map<String, String> values = new LinkedHashMap<>();
    values.put("on", "2026-11-09");
    values.put("by", "a person");
    values.put("exemptions", "abc");
    KeyValueFile file = new KeyValueFile(dir.resolve("sealed/approved"), "the approval file");
    file.write("a comment", values);
    String text = Files.readString(dir.resolve("sealed/approved"));
    assertEquals("#a comment\n#<stamp>\nby=a person\nexemptions=abc\non=2026-11-09\n",
        text.replaceAll("(?m)^#(Mon|Tue|Wed|Thu|Fri|Sat|Sun) .*$", "#<stamp>"));
    assertEquals(Map.of("on", "2026-11-09", "by", "a person", "exemptions", "abc"), file.read());
  }

  @Test
  void noFileHoldsNothingAndAnUnreadableOneIsSaid() throws IOException {
    assertEquals(Map.of(), new KeyValueFile(dir.resolve("absent"), "absent").read());
    Files.createDirectories(dir.resolve("a-dir"));
    UncheckedIOException thrown = assertThrows(UncheckedIOException.class,
        () -> new KeyValueFile(dir.resolve("a-dir"), "the approval file " + dir.resolve("a-dir")).read());
    assertEquals("could not read the approval file " + dir.resolve("a-dir"), thrown.getMessage());
  }
}
