package com.fpetrola.cerco.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.Where;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SealFileTest {

  private Set<Signature> signatures(String... texts) {
    return new TreeSet<>(Stream.of(texts).map(Signature::new).toList());
  }

  private Member offered(String signature) {
    return new Member(new Signature(signature), new Exposure(Openness.PUBLIC, MemberKind.OFFER), Set.of(),
        new Where("src/main/java/p/Box.java", 1, signature));
  }

  @Test
  void signaturesComeBackAsTheyWereWrittenGroupedByType(@TempDir Path dir) throws IOException {
    Set<Signature> signatures = signatures("p.Box class", "p.Box#<init>(int)",
        "<T extends java.util.List<String>> p.Box#held(java.util.function.Supplier<T>): T", "p.Shown interface",
        "p.Shown#show(String): void", "p.Outer.Inner#say(\"x\"): void", "q.Only#MAX: int");
    SealFile file = new SealFile(dir.resolve("m.yaml"));
    file.write(new ModulePath("m"), signatures);
    assertEquals(signatures, file.signatures());
    String text = Files.readString(dir.resolve("m.yaml"));
    assertTrue(text.contains("  \"p.Box\":\n    kind: class\n    members:\n"), text);
  }

  @Test
  void anEmptySealIsStillASeal(@TempDir Path dir) {
    SealFile file = new SealFile(dir.resolve("_root.yaml"));
    file.write(ModulePath.ROOT, Set.of());
    assertTrue(Files.isRegularFile(dir.resolve("_root.yaml")));
    assertEquals(Set.of(), file.signatures());
  }

  @Test
  void eachLineSaysTheTypeBelowItAndTheSignatureItHolds() {
    assertEquals("p.Box", SealLine.parse("  \"p.Box\":").typeAfter("p.Other"));
    assertEquals(Optional.of(new Signature("p.Box class")), SealLine.parse("    kind: class").signature("p.Box"));
    assertEquals(Optional.of(new Signature("<T> p.Box#held(): T")),
        SealLine.parse("      - \"<T> held(): T\"").signature("p.Box"));
    assertEquals(Optional.empty(), SealLine.parse("    members:").signature("p.Box"));
    assertEquals("p.Box", SealLine.parse("module: \"m\"").typeAfter("p.Box"));
    assertEquals(Optional.of(new Signature("p.Box class")), SealLine.parseLegacy("p.Box class").signature(""));
    assertEquals(Optional.empty(), SealLine.parseLegacy("  ").signature(""));
  }

  @Test
  void aSealOfAnEarlierVersionIsReadAndBecomesYamlOnTheNextWrite(@TempDir Path dir) throws IOException {
    Files.writeString(dir.resolve("m.txt"), "p.Shown interface\np.Shown#show(String): void\n");
    Seal seal = new Seal(dir);
    ModulePath m = new ModulePath("m");
    assertTrue(seal.covers(m));
    assertEquals(List.of(new Signature("p.Shown interface"), new Signature("p.Shown#show(String): void")),
        seal.signed(m));
    seal.grow(m, List.of(new Signature("p.Shown#hide(): void")));
    assertFalse(Files.exists(dir.resolve("m.txt")));
    assertEquals(3, new SealFile(dir.resolve("m.yaml")).signatures().size());
  }

  @Test
  void onlyAProjectNeverSealedIsAdoptedAndTheWholeRunAdoptsEveryModule(@TempDir Path dir) {
    Seal seal = new Seal(dir);
    Adoption adoption = seal.adoption().orElseThrow();
    adoption.adopt(ModulePath.ROOT, List.of(offered("p.Box class")));
    adoption.adopt(new ModulePath("m2"), List.of(offered("q.Other class")));
    adoption.adopt(ModulePath.ROOT, List.of(offered("p.Late class")));
    assertEquals(List.of(new Signature("p.Box class")), seal.signed(ModulePath.ROOT));
    assertEquals(List.of(new Signature("q.Other class")), seal.signed(new ModulePath("m2")));
    assertEquals(Optional.empty(), seal.adoption().map(Adoption::getClass));
  }

  @Test
  void whatIsNoLongerOfferedLeavesTheSealAndIsListedUntilTheNextSignature(@TempDir Path dir) {
    Seal seal = new Seal(dir);
    ModulePath core = new ModulePath("lib/core");
    seal.adoption().orElseThrow().adopt(core, List.of(offered("r.Core class"), offered("r.Core#MAX: int")));
    assertEquals(List.of(new Signature("r.Core#MAX: int")), seal.shrink(core, List.of(offered("r.Core class"))));
    assertEquals(List.of("lib/core: r.Core#MAX: int"), seal.dropped());
    assertTrue(seal.had(new Signature("r.Core#MAX: int")));
    seal.grow(core, List.of());
    assertEquals(List.of(), seal.dropped());
  }
}
