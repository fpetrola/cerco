package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.BaselineStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What was loosened is added after what was, told as one problem, and cleared only by a person's acceptance. */
class LooseningRecordTest {

  @Test
  void addsAfterWhatWasTellsTheFirstAndClears(@TempDir Path dir) {
    BaselineStore store = new BaselineStore(dir);
    LooseningRecord record = new LooseningRecord(store);
    assertEquals(Optional.empty(), record.problem());
    record.add(List.of(new Solved("no-switch", List.of("a|A|switch"))));
    record.add(List.of(new Solved("no-cast", List.of("b|B|cast", "c|C|cast")), new Solved("no-switch", List.of())));
    assertEquals(List.of("no-switch\ta|A|switch", "no-cast\tb|B|cast", "no-cast\tc|C|cast"), store.lines("loosened"));
    assertTrue(record.problem().orElseThrow().startsWith("3 frozen finding(s) left the baseline"));
    assertTrue(record.problem().orElseThrow().contains("the first: no-switch\ta|A|switch). A person reviews"));
    record.clear();
    assertFalse(Files.exists(dir.resolve("loosened")));
    assertEquals(Optional.empty(), record.problem());
  }
}
