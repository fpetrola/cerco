package com.fpetrola.cerco.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.Aftermath;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.SourceFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What a whole run offered is handed over as what to do after it; only following that writes the seal. */
class SealUpkeepTest {

  private List<Member> offered(Path root, String code) throws IOException {
    Path file = root.resolve("src/main/java/p/Shown.java");
    Files.createDirectories(file.getParent());
    Files.writeString(file, code);
    ParsedFile parsed = new Parser().parseAll(List.of(new SourceFile(root, file))).get(0);
    return new Offered(parsed).members();
  }

  @Test
  void beingHandedTheOffersWritesNothingFollowingThemSealsWhatWasNeverSealed(@TempDir Path root) throws IOException {
    Path directory = root.resolve("seal");
    Seal seal = new Seal(directory);
    Aftermath after = new SealUpkeep(seal)
        .after(Map.of(ModulePath.ROOT, offered(root, "package p; public interface Shown { void show(); }")));
    assertFalse(Files.exists(directory));
    after.follow();
    assertEquals(List.of("p.Shown interface", "p.Shown#show(): void"),
        seal.signed(ModulePath.ROOT).stream().map(Signature::text).toList());
  }

  @Test
  void keepingDropsWhatIsOfferedNoMoreAndNothingElse(@TempDir Path root) throws IOException {
    Seal seal = new Seal(root.resolve("seal"));
    SealUpkeep upkeep = new SealUpkeep(seal);
    upkeep.keep(Map.of(ModulePath.ROOT, offered(root, "package p; public interface Shown { void show(); }")));
    Aftermath after = upkeep.after(Map.of(ModulePath.ROOT, offered(root, "package p; public interface Shown { }")));
    assertEquals(List.of(), seal.dropped());
    after.follow();
    assertEquals(List.of(": p.Shown#show(): void"), seal.dropped());
  }

  @Test
  void aWholeRunWithNothingToOfferSealsTheProjectEmpty(@TempDir Path root) {
    Seal seal = new Seal(root.resolve("seal"));
    new SealUpkeep(seal).keep(Map.of());
    assertTrue(Files.isRegularFile(root.resolve("seal/_root.yaml")));
    assertEquals(List.of(), seal.signed(ModulePath.ROOT));
  }
}
