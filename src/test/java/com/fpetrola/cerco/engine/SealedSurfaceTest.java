package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.surface.ModulePath;
import com.fpetrola.cerco.surface.Proposal;
import com.fpetrola.cerco.surface.Seal;
import com.fpetrola.cerco.surface.Signature;
import java.time.LocalDate;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The sealed surface through the engine: adopted once, grown only by a signature, shrunk freely. */
class SealedSurfaceTest {
  private static final String SHOWN = "package p; public interface Shown { void show(String text); }";
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-13T00:00:00Z"), ZoneOffset.UTC);
  private final Settings sealing = new Settings(400, 40, Settings.DEFAULTS.utilitySuffixes(),
      Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), 10, false, List.of(), true, List.of(),
      Optional.of("public"));

  private Path write(Path root, String name, String code) throws IOException {
    Path file = root.resolve(name);
    Files.createDirectories(file.getParent());
    Files.writeString(file, code);
    return file;
  }

  private Scope whole(Path root) {
    return new FullScope("all", new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(root.resolve("src/main/java"), root.resolve("m2/src/main/java"))));
  }

  private Scope only(Path root, Path file) {
    return new PartialScope("edit", new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(file.getParent()))
        .stream().filter(source -> source.absolute().equals(file)).toList());
  }

  private List<String> unsigned(Outcome outcome) {
    return outcome.fresh().stream().filter(finding -> finding.rule().equals("sealed-surface"))
        .map(Finding::detail).toList();
  }

  private List<String> seal(Path root, String module) throws IOException {
    assertTrue(Files.isRegularFile(root.resolve(".cerco/sealed/surface").resolve(module + ".yaml")));
    return new Seal(root.resolve(".cerco/sealed/surface")).signed(new ModulePath(module)).stream()
        .map(Signature::text).toList();
  }

  private Engine adopted(Path root) throws IOException {
    write(root, "src/main/java/p/Shown.java", SHOWN);
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    assertEquals(List.of(), unsigned(engine.run(whole(root))));
    return engine;
  }

  /** Every file under .cerco, and what the seal's files say, as the runs left them. */
  private String written(Path root) throws IOException {
    StringBuilder out = new StringBuilder();
    try (java.util.stream.Stream<Path> files = Files.walk(root.resolve(".cerco"))) {
      for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
        String name = root.relativize(file).toString();
        out.append(name).append('\n');
        if (name.startsWith(".cerco/sealed/surface")) {
          out.append(Files.readString(file)).append("--\n");
        }
      }
    }
    return out.toString();
  }

  /**
   * What the runs of a sealed project leave on disk, in order: a freeze writes no seal, the first whole run adopts
   * one per module, a run over an edit touches none, and a whole run drops what is offered no more and notes it.
   */
  @Test
  void theRunsOfASealedProjectWriteTheSameFilesTheyAlwaysDid(@TempDir Path root) throws IOException {
    String baseline = """
        .cerco/sealed/baseline/digests
        .cerco/sealed/baseline/frozen
        .cerco/sealed/baseline/self
        """;
    String other = """
        .cerco/sealed/surface/m2.yaml
        # What a person signed of this module's surface; cerco:approve grows it.
        module: "m2"
        types:
          "q.Other":
            kind: interface
            members:
              - "go(): void"
        --
        """;
    String adopted = baseline + """
        .cerco/sealed/surface/_root.yaml
        # What a person signed of this module's surface; cerco:approve grows it.
        module: "the project"
        types:
          "p.Shown":
            kind: interface
            members:
              - "show(String): void"
        --
        """ + other;
    write(root, "src/main/java/p/Shown.java", SHOWN);
    write(root, "m2/src/main/java/q/Other.java", "package q; public interface Other { void go(); }");
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    assertEquals(baseline, written(root));
    engine.run(whole(root));
    assertEquals(adopted, written(root));
    Path shown = write(root, "src/main/java/p/Shown.java", SHOWN.replace("show(", "display("));
    engine.run(only(root, shown));
    assertEquals(adopted, written(root));
    engine.run(whole(root));
    assertEquals(baseline + """
        .cerco/sealed/surface/_root.yaml
        # What a person signed of this module's surface; cerco:approve grows it.
        module: "the project"
        types:
          "p.Shown":
            kind: interface
        --
        .cerco/sealed/surface/dropped.txt
        : p.Shown#show(String): void
        --
        """ + other + """
        .cerco/surface/pending/proposal.md
        """, written(root));
  }

  @Test
  void aProjectNeverSealedIsSealedAsItStands(@TempDir Path root) throws IOException {
    adopted(root);
    assertEquals(List.of("p.Shown interface", "p.Shown#show(String): void"), seal(root, "_root"));
  }

  @Test
  void aRunOverAFewFilesNeverShrinksTheSeal(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    Path other = write(root, "src/main/java/p/Other.java", "package p; public interface Other { void go(); }");
    engine.run(whole(root));
    engine.run(only(root, other));
    assertTrue(seal(root, "_root").contains("p.Shown#show(String): void"));
    assertTrue(Files.readString(root.resolve(".cerco/surface/pending/proposal.md")).contains("p.Other#go(): void"));
    assertEquals(List.of(), new Seal(root.resolve(".cerco/sealed/surface")).dropped());
  }

  @Test
  void whatAClassAlreadyOfferedWhenTheSealArrivesIsFrozenAndWhatItGrowsLaterIsRed(@TempDir Path root)
      throws IOException {
    write(root, "src/main/java/p/Box.java", "package p; class Box implements Shown { @Override public void show(String"
        + " text) { } void old() { } }");
    Engine engine = adopted(root);
    Path box = write(root, "src/main/java/p/Box.java", "package p; class Box implements Shown { @Override public void"
        + " show(String text) { } void old() { } void grown() { } }");
    assertEquals(List.of("Box.grown (0 parameters) is promised by no interface Box implements"),
        engine.run(whole(root)).fresh().stream().filter(finding -> finding.rule().equals("unpromised-member"))
            .map(Finding::detail).toList());
  }

  @Test
  void anEntranceTheReachNeverSealsIsFrozenWhenTheSealArrives(@TempDir Path root) throws IOException {
    write(root, "src/main/java/p/Shown.java", SHOWN);
    write(root, "src/main/java/p/Box.java", "package p; public class Box implements Shown { public Box() { }"
        + " @Override public void show(String text) { } }");
    Workspace workspace = new Workspace(new Layout(root), new Settings(400, 40, Settings.DEFAULTS.utilitySuffixes(),
        Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), 10, false, List.of(), true, List.of(),
        Optional.of("interfaces")), "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    engine.run(whole(root));
    assertEquals(List.of(), engine.run(whole(root)).fresh());
  }

  @Test
  void aNewPublicMethodIsRedOnTheEditItself(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    Path shown = write(root, "src/main/java/p/Shown.java",
        SHOWN.replace("}", " void hide(); }").replace("); } void", "); void"));
    Outcome edit = engine.run(only(root, shown));
    assertEquals(List.of("p.Shown#hide(): void is not in the sealed surface of the project"), unsigned(edit));
    assertFalse(edit.green());
  }

  @Test
  void aRenameIsANewMemberAndTheOldOneLeavesTheSealByItself(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    write(root, "src/main/java/p/Shown.java", SHOWN.replace("show(", "display("));
    Outcome run = engine.run(whole(root));
    assertEquals(List.of("p.Shown#display(String): void is not in the sealed surface of the project"),
        unsigned(run));
    assertEquals(List.of("p.Shown interface"), seal(root, "_root"));
  }

  @Test
  void takingAMemberBackShrinksTheSealAndOwesNothing(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    write(root, "src/main/java/p/Shown.java", "package p; public interface Shown { }");
    Outcome run = engine.run(whole(root));
    assertEquals(List.of(), unsigned(run));
    assertTrue(run.owed().isEmpty(), run.owed().toString());
    assertEquals(List.of("p.Shown interface"), seal(root, "_root"));
  }

  @Test
  void aModuleAddedAfterTheSealStartsEmpty(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    write(root, "m2/src/main/java/q/Other.java", "package q; public class Other { }");
    Outcome run = engine.run(whole(root));
    assertEquals(List.of("q.Other class is not in the sealed surface of m2"), unsigned(run));
  }

  @Test
  void withoutTheSettingThereIsNoSeal(@TempDir Path root) throws IOException {
    write(root, "src/main/java/p/Shown.java", SHOWN);
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    engine.run(whole(root));
    assertFalse(Files.exists(root.resolve(".cerco/sealed/surface")));
  }

  private Path grown(Path root) throws IOException {
    return write(root, "src/main/java/p/Shown.java",
        "package p; public interface Shown { void show(String text); void hide(); }");
  }

  private void complete(Path root) throws IOException {
    write(root, "src/test/java/p/ShownContract.java", "package p; abstract class ShownContract { void hidden(Shown shown) { shown.hide(); } }");
    Path proposal = root.resolve(".cerco/surface/pending/proposal.md");
    String text = Files.readString(proposal);
    Files.writeString(proposal, text
        .replaceFirst("(## Need\\n\\n)<!--.*?-->", "$1" + "A view has to take its text away again when the data it "
            + "shows is gone, and nothing sealed can do that: show only puts text in, so the empty view would keep the "
            + "last value it was given.")
        .replaceFirst("(## Considered\\n\\n)<!--.*?-->", "$1p.Shown#show with an empty text: it reads as data.")
        .replaceFirst("(## Removes\\n\\n)<!--.*?-->", "$1none")
        .replaceFirst("(## Contract\\n\\n)<!--.*?-->", "$1src/test/java/p/ShownContract.java"));
  }

  @Test
  void anIncompleteProposalIsTheAgentsRed(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    grown(root);
    Outcome run = engine.run(whole(root));
    assertEquals(1, unsigned(run).size());
    assertTrue(Files.readString(root.resolve(".cerco/surface/pending/proposal.md")).contains("`p.Shown#hide(): void`"));
    assertTrue(run.noted("Need"), run.notes().toString());
    assertTrue(run.awaitingSignature().isEmpty());
  }

  @Test
  void aCompleteProposalWaitsForAPersonAndTheirSignatureGrowsTheSeal(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    grown(root);
    engine.run(whole(root));
    complete(root);
    Outcome run = engine.run(whole(root));
    assertEquals(List.of(), unsigned(run));
    assertEquals(1, run.awaitingSignature().size());
    assertTrue(run.problems().stream().anyMatch(problem -> problem.contains("is complete")), run.problems().toString());
    assertTrue(run.forPerson().stream().map(Waiting::what).toList().contains("surface proposal"),
        run.forPerson().toString());
    Seal seal = new Seal(root.resolve(".cerco/sealed/surface"));
    new Proposal(new Layout(root), seal).sign(run.awaitingSignature(), "a person", LocalDate.of(2026, 11, 13));
    assertTrue(seal(root, "_root").contains("p.Shown#hide(): void"));
    assertFalse(Files.exists(root.resolve(".cerco/surface/pending/proposal.md")));
    assertTrue(Files.readString(root.resolve(".cerco/sealed/surface/signed/0001.md")).contains("signed by a person on 2026-11-13"));
    Outcome after = engine.run(whole(root));
    assertEquals(List.of(), unsigned(after));
    assertTrue(after.awaitingSignature().isEmpty());
  }

  @Test
  void whatLeftTheSealIsListedUntilTheNextSignature(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    write(root, "src/main/java/p/Shown.java", "package p; public interface Shown { }");
    engine.run(whole(root));
    Seal seal = new Seal(root.resolve(".cerco/sealed/surface"));
    assertEquals(List.of(": p.Shown#show(String): void"), seal.dropped());
    seal.grow(ModulePath.ROOT, List.of());
    assertEquals(List.of(), seal.dropped());
  }

  @Test
  void aConsideredMemberThatIsNotSealedDoesNotCount(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    grown(root);
    engine.run(whole(root));
    complete(root);
    Path proposal = root.resolve(".cerco/surface/pending/proposal.md");
    Files.writeString(proposal, Files.readString(proposal).replace("p.Shown#show", "p.Shown#paint"));
    assertTrue(engine.run(whole(root)).noted("Considered"));
  }

  @Test
  void aFirstDesignHasNothingSealedToConsider(@TempDir Path root) throws IOException {
    write(root, ".cerco/sealed/surface/_root.txt", "");
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    Engine engine = workspace.engine();
    write(root, "m2/src/main/java/q/Other.java", "package q; public interface Other { void go(); }");
    engine.freeze(whole(root));
    engine.run(whole(root));
    write(root, "src/test/java/p/OtherContract.java", "package p; abstract class OtherContract { void went(q.Other other) { other.go(); } }");
    Path proposal = root.resolve(".cerco/surface/pending/proposal.md");
    String filled = Files.readString(proposal)
        .replaceFirst("(## Need\\n\\n)<!--.*?-->", "$1" + "x".repeat(160))
        .replaceFirst("(## Removes\\n\\n)<!--.*?-->", "$1none")
        .replaceFirst("(## Contract\\n\\n)<!--.*?-->", "$1src/test/java/p/OtherContract.java");
    Files.writeString(proposal, filled.replaceFirst("(## Considered\\n\\n)<!--.*?-->", "$1none"));
    assertTrue(engine.run(whole(root)).noted("Considered"));
    Files.writeString(proposal, filled.replaceFirst("(## Considered\\n\\n)<!--.*?-->",
        "$1none: m2 is new, its first design has nothing sealed to weigh"));
    Outcome run = engine.run(whole(root));
    assertEquals(2, run.awaitingSignature().size(), run.notes().toString());
  }

  @Test
  void aProjectWithoutCodeIsSealedEmptySoItsFirstDesignIsProposed(@TempDir Path root) throws IOException {
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    engine.run(whole(root));
    assertEquals(List.of(), seal(root, "_root"));
    grown(root);
    assertEquals(3, unsigned(engine.run(whole(root))).size());
  }

  @Test
  void aSignedMemberThatMovesToAnotherModuleNeedsNoNewContract(@TempDir Path root) throws IOException {
    Engine engine = adopted(root);
    Files.delete(root.resolve("src/main/java/p/Shown.java"));
    write(root, "m2/src/main/java/p/Shown.java", SHOWN);
    engine.run(whole(root));
    complete(root);
    write(root, "src/test/java/p/ShownContract.java", "package p; abstract class ShownContract { }");
    Outcome run = engine.run(whole(root));
    assertEquals(2, run.awaitingSignature().size(), run.notes().toString());
  }
}
