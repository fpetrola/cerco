package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.surface.Proposal;
import com.fpetrola.cerco.surface.Seal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** While the proposal lacks something its findings stay the agent's and what it lacks is noted. */
class SurfaceProposalStepTest {
  private final Finding unsigned = new Finding("sealed-surface", "src/main/java/p/A.java", 1,
      Key.parse("src/main/java/p/A.java|p.A#run(): void"), "p.A#run(): void is not in the sealed surface");

  private SurfaceProposalStep step(Path root) {
    Layout layout = new Layout(root);
    return new SurfaceProposalStep(new Proposal(layout, new Seal(layout.seal())));
  }

  @Test
  void nothingUnsignedAwaitsNothingAndSaysNothing(@TempDir Path root) {
    RunLog log = new RunLog();
    assertEquals(List.of(), step(root).awaiting(List.of(), new FullScope("all", List.of()), log));
    assertEquals(List.of(), log.notes());
    assertEquals(List.of(), log.problems());
  }

  @Test
  void anIncompleteProposalKeepsTheFindingsTheAgentsAndNotesWhatItLacks(@TempDir Path root) {
    RunLog log = new RunLog();
    assertEquals(List.of(), step(root).awaiting(List.of(unsigned), new PartialScope("quick", List.of()), log));
    assertEquals(List.of(".cerco/surface/pending/proposal.md does not exist yet: a whole run (mvn cerco:audit) "
        + "writes it"), log.notes());
    assertEquals(List.of(), log.problems());
  }

  @Test
  void aWholeRunWritesTheProposalItAsksFor(@TempDir Path root) {
    RunLog log = new RunLog();
    step(root).awaiting(List.of(unsigned), new FullScope("all", List.of()), log);
    assertEquals(true, Files.isRegularFile(new Layout(root).proposal()));
    assertEquals(false, log.notes().isEmpty());
  }
}
