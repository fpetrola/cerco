package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.Digest;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.SealedSurface;
import com.fpetrola.cerco.surface.Reach;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** One root's collaborators, built once from where its files are and handed to the engine and the goals. */
class WorkspaceTest {
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-13T00:00:00Z"), ZoneOffset.UTC);
  private final Settings sealing = new Settings(400, 40, Settings.DEFAULTS.utilitySuffixes(),
      Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), 10, false, List.of(), true, List.of(),
      Optional.of(Reach.PUBLIC.word()));

  private Scope whole(Path root) {
    return new FullScope("all", new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(root.resolve("src/main/java"))));
  }

  @Test
  void itIsBuiltFromAnEmptyRootWithoutWritingAnything(@TempDir Path root) throws IOException {
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    assertFalse(workspace.frozen());
    assertTrue(workspace.rules().ids().contains(SealedSurface.ID));
    assertTrue(workspace.witness().problems().isEmpty());
    try (var files = Files.list(root)) {
      assertEquals(List.of(), files.toList());
    }
  }

  @Test
  void theEngineItBuildsWorksOnItsBaselineAndItsSeal(@TempDir Path root) throws IOException {
    Path shown = root.resolve("src/main/java/p/Shown.java");
    Files.createDirectories(shown.getParent());
    Files.writeString(shown, "package p; public interface Shown { void show(); }");
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    workspace.engine().freeze(whole(root));
    assertTrue(workspace.frozen());
    assertEquals(List.of(), workspace.engine().run(whole(root)).fresh());
    assertTrue(Files.isRegularFile(root.resolve(".cerco/sealed/surface/_root.yaml")));
    assertEquals(List.of(), workspace.droppedFromSeal());
  }

  @Test
  void aSignatureCoversTheExemptionsAndAConfigurationThatIsNotTheDefaults(@TempDir Path root) {
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    Signing signing = workspace.signing();
    assertEquals(Digest.of(sealing.fingerprint()).hex(), signing.configDigest());
    signing.approve(signing.load(), "a person", LocalDate.of(2026, 11, 13));
    assertEquals(root.resolve(".cerco/sealed/approved"), signing.approvalFile());
    assertTrue(signing.signed().valid());
    Settings other = new Settings(300, 40, Settings.DEFAULTS.utilitySuffixes(), Settings.DEFAULTS.factoryPrefixes(),
        Settings.DEFAULTS.generatedGlobs(), 10, false, List.of(), true, List.of(), Optional.of(Reach.PUBLIC.word()));
    assertFalse(new Workspace(new Layout(root), other, "1.0", clock).signing().signed().valid());
  }
}
