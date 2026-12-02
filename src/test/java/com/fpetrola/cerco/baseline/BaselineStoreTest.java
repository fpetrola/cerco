package com.fpetrola.cerco.baseline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.Narrowing;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BaselineStoreTest {

  @Test
  void roundTripsAndRemovesEmptyFiles(@TempDir Path dir) {
    BaselineStore store = new BaselineStore(dir.resolve("baseline"));
    assertFalse(store.exists());
    store.markFrozen(LocalDate.of(2026, 11, 9), java.util.List.of("no-switch"));
    assertTrue(store.exists());
    assertEquals(Optional.of("2026-11-09"), store.frozenOn());
    store.counted("rule", Narrowing.NEVER).write(Multiset.of(List.of("a|k", "a|k", "b|k with spaces")));
    assertEquals(2, store.counted("rule", Narrowing.NEVER).frozen().count("a|k"));
    assertEquals(3, store.counted("rule", Narrowing.NEVER).frozen().total());
    store.ceilinged("sizes", 400).write(Map.of("a|file", 500));
    assertEquals(Map.of("a|file", 500), store.ceilinged("sizes", 400).frozen());
    store.counted("rule", Narrowing.NEVER).write(new Multiset());
    assertFalse(Files.exists(dir.resolve("baseline/rule.txt")));
    assertEquals(0, store.counted("rule", Narrowing.NEVER).frozen().total());
  }

  @Test
  void aRuleAsksTheKeysItFrozeWithoutReadingTheFile(@TempDir Path dir) throws java.io.IOException {
    BaselineStore store = new BaselineStore(dir);
    assertEquals(java.util.Set.of(), store.keysOf("plural-name"));
    Files.writeString(dir.resolve("plural-name.txt"),
        "# cerco baseline v1 plural-name: count, key\n2\tsrc/main/java/p/A.java|RadioButtons\n1\tb|Keys\n");
    assertEquals(java.util.Set.of("src/main/java/p/A.java|RadioButtons", "b|Keys"), store.keysOf("plural-name"));
  }

  @Test
  void aFileWithConflictMarkersIsNamed(@TempDir Path dir) throws java.io.IOException {
    BaselineStore store = new BaselineStore(dir);
    Files.writeString(dir.resolve("frozen"), "<<<<<<< Updated upstream\na\n=======\nc\n>>>>>>> Stashed changes\n");
    IllegalStateException failure = org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
        () -> store.lines("frozen"));
    assertTrue(failure.getMessage().contains("frozen has git conflict markers"), failure.getMessage());
  }

  @Test
  void whatCercoRecordsOfItsRunsKeepsTheCommittedSide(@TempDir Path dir) throws java.io.IOException {
    BaselineStore store = new BaselineStore(dir);
    Files.writeString(dir.resolve("self"),
        "x\ty\n<<<<<<< Updated upstream\na\tb\n=======\nc\td\n>>>>>>> Stashed changes\nz\tw\n");
    assertEquals(List.of("x\ty", "a\tb", "z\tw"), store.lines("self"));
    assertEquals("x\ty\na\tb\nz\tw\n", Files.readString(dir.resolve("self")));
  }
}
