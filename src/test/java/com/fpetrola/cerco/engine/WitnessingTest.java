package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** With no baseline nothing is kept as witness, and a note says every finding counts as new. */
class WitnessingTest {

  @Test
  void withNoBaselineItNotesWhyAndKeepsNothing(@TempDir Path dir) {
    BaselineStore store = new BaselineStore(dir);
    Witnessing witnessing = new Witnessing(new Witness(store, new RuleCatalog(Settings.DEFAULTS)), store);
    RunLog log = new RunLog();
    witnessing.witnessed(new FullScope("all", List.of()), new DigestSheet(), log);
    assertEquals(List.of("no baseline is frozen yet: every finding counts as new until `mvn verify` freezes the "
        + "project"), log.notes());
    assertEquals(List.of(), log.problems());
    assertFalse(Files.exists(dir.resolve("digests")));
  }
}
