package com.fpetrola.cerco.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.SourceFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What a whole run offered is told to the upkeep; only keeping it writes the seal. */
class SealUpkeepTest {

  private List<Member> offered(Path root, String code) throws IOException {
    Path file = root.resolve("src/main/java/p/Shown.java");
    Files.createDirectories(file.getParent());
    Files.writeString(file, code);
    ParsedFile parsed = new Parser().parseAll(List.of(new SourceFile(root, file))).get(0);
    return new Offered(parsed).members();
  }

  @Test
  void beingToldWritesNothingKeepingSealsWhatWasNeverSealed(@TempDir Path root) throws IOException {
    Path directory = root.resolve("seal");
    Seal seal = new Seal(directory);
    SealUpkeep upkeep = new SealUpkeep(seal);
    upkeep.offered(Map.of(ModulePath.ROOT, offered(root, "package p; public interface Shown { void show(); }")));
    assertFalse(Files.exists(directory));
    upkeep.keep();
    assertEquals(List.of("p.Shown interface", "p.Shown#show(): void"),
        seal.signed(ModulePath.ROOT).stream().map(Signature::text).toList());
  }

  @Test
  void keepingDropsWhatIsOfferedNoMoreOnceAndForgetsWhatItWasTold(@TempDir Path root) throws IOException {
    Seal seal = new Seal(root.resolve("seal"));
    SealUpkeep upkeep = new SealUpkeep(seal);
    upkeep.offered(Map.of(ModulePath.ROOT, offered(root, "package p; public interface Shown { void show(); }")));
    upkeep.keep();
    upkeep.offered(Map.of(ModulePath.ROOT, offered(root, "package p; public interface Shown { }")));
    upkeep.keep();
    assertEquals(List.of(": p.Shown#show(): void"), seal.dropped());
    seal.grow(ModulePath.ROOT, List.of());
    upkeep.keep();
    assertTrue(seal.dropped().isEmpty());
  }

  @Test
  void aWholeRunWithNothingToOfferSealsTheProjectEmpty(@TempDir Path root) {
    Seal seal = new Seal(root.resolve("seal"));
    SealUpkeep upkeep = new SealUpkeep(seal);
    upkeep.offered(Map.of());
    upkeep.keep();
    assertTrue(Files.isRegularFile(root.resolve("seal/_root.yaml")));
    assertEquals(List.of(), seal.signed(ModulePath.ROOT));
  }
}
