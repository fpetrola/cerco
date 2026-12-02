package com.fpetrola.cerco.golden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.ParsedFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The frozen corpus reads as projects: cerco as it was, then each smell case, files named without their .txt. */
class GoldenCorpusTest {

  private void write(Path file, String text) throws IOException {
    Files.createDirectories(file.getParent());
    Files.writeString(file, text);
  }

  @Test
  void eachCaseIsAProjectWhoseTestsAreHeard(@TempDir Path corpus) throws IOException {
    write(corpus.resolve("cerco/src/main/java/p/B.java.txt"), "package p; class B {}");
    write(corpus.resolve("cerco/src/main/java/p/A.java.txt"), "package p; class A {}");
    write(corpus.resolve("cerco/src/test/java/p/ATest.java.txt"), "package p; class ATest {}");
    write(corpus.resolve("smells/Some/case/m/src/main/java/q/C.java.txt"), "package q; class C {");
    List<CorpusUnit> units = new GoldenCorpus(corpus).units();
    assertEquals(List.of("cerco", "smells/Some/case"), units.stream().map(CorpusUnit::name).toList());
    assertEquals(List.of("src/main/java/p/A.java", "src/main/java/p/B.java"),
        units.get(0).sources().stream().map(ParsedFile::name).toList());
    assertEquals(List.of("src/test/java/p/ATest.java"), units.get(0).tests().stream().map(ParsedFile::name).toList());
    assertTrue(units.get(1).sources().get(0).problem().isPresent());
    assertEquals("m/src/main/java/q/C.java", units.get(1).sources().get(0).name());
  }

  @Test
  void theCommittedCorpusHasCercoAndItsSmells() {
    List<CorpusUnit> units = new GoldenCorpus().units();
    assertEquals("cerco", units.get(0).name());
    assertTrue(units.get(0).sources().size() > 100);
    assertTrue(units.get(0).tests().size() > 20);
    assertTrue(units.size() > 100);
  }
}
