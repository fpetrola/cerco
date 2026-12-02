package com.fpetrola.cerco.baseline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.Digest;
import com.fpetrola.cerco.model.Settings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The digests of the files, of the project and of this cerco's defaults, kept as a digest and a name per line. */
class DigestBookTest {
  private final String defaults = Digest.of(Settings.DEFAULTS.fingerprint()).hex();

  @Test
  void aRunOverAPartKeepsItsFilesAndTheDefaultsButNoProjectDigest(@TempDir Path dir) {
    DigestBook book = new DigestBook(new BaselineStore(dir));
    book.keepSome(Map.of("b.java", "2", "a.java", "1"));
    assertEquals(Map.of("a.java", "1", "b.java", "2"), book.files());
    assertEquals(List.of("1\ta.java", "2\tb.java"), new BaselineStore(dir).lines(DigestBook.DIGESTS));
    assertEquals(List.of(defaults + "\tdefaults"), new BaselineStore(dir).lines(DigestBook.SELF));
    assertFalse(book.projectIs("anything"));
  }

  @Test
  void aRunOverTheWholeProjectAlsoKeepsTheProjectsDigest(@TempDir Path dir) {
    DigestBook book = new DigestBook(new BaselineStore(dir));
    book.keepAll(Map.of("a.java", "1"), "p");
    assertTrue(book.projectIs("p"));
    assertEquals(Optional.empty(), book.defaultsChanged());
  }

  @Test
  void otherDefaultsAreAProblemUntilAPersonAcceptsThem(@TempDir Path dir) throws IOException {
    BaselineStore store = new BaselineStore(dir);
    store.writeLines(DigestBook.SELF, List.of("old\tdefaults", "p\tproject"));
    DigestBook book = new DigestBook(store);
    assertTrue(book.defaultsChanged().orElseThrow().startsWith("this cerco's defaults are not the ones"));
    book.acceptDefaults();
    assertEquals(Optional.empty(), book.defaultsChanged());
    assertTrue(book.projectIs("p"));
  }

  @Test
  void aConflictInWhatCercoRecordsIsResolvedToTheCommittedSide(@TempDir Path dir) throws IOException {
    Files.writeString(dir.resolve(DigestBook.DIGESTS), "<<<<<<< HEAD\n1\ta.java\n=======\n9\ta.java\n>>>>>>> other\n");
    assertEquals(Map.of("a.java", "1"), new DigestBook(new BaselineStore(dir)).files());
  }
}
