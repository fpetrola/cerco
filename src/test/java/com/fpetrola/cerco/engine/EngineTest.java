package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.model.Layout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.baseline.Multiset;
import com.fpetrola.cerco.exemptions.Approval;
import com.fpetrola.cerco.model.Digest;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Narrowing;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EngineTest {
  private static final String SWITCHY = "package p; class A { int f(int x) { switch (x) { default: return 1; } } }";
  private static final String CLEAN = "package p; class B { int f(int x) { return x; } }";
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-09T00:00:00Z"), ZoneOffset.UTC);

  private Path write(Path root, String name, String code) throws IOException {
    Path file = root.resolve("src/main/java/p").resolve(name);
    Files.createDirectories(file.getParent());
    Files.writeString(file, code);
    return file;
  }

  /** The baseline of a root as the workspace over it keeps it. */
  private BaselineStore store(Path root) {
    return new BaselineStore(new Layout(root).baseline());
  }

  private Scope whole(Path root) {
    return new FullScope("test", new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(root.resolve("src/main/java"))));
  }

  @Test
  void aFileMarkedGeneratedLeavesTheBaselineOnlyWhenAPersonAcceptsIt(@TempDir Path root) throws IOException {
    Path a = write(root, "A.java", SWITCHY);
    write(root, "B.java", CLEAN);
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    Files.writeString(a, SWITCHY.replace("class A", "@javax.annotation.processing.Generated(\"tool\") class A"));
    Outcome marked = engine.run(whole(root));
    assertFalse(marked.green(), marked.toString());
    assertTrue(marked.owed().isEmpty(), marked.owed().toString());
    assertTrue(marked.problems().stream().anyMatch(problem -> problem.contains("now generated")),
        marked.problems().toString());
  }

  @Test
  void testsAreHeardButNeverJudged(@TempDir Path root) throws IOException {
    write(root, "B.java", CLEAN);
    Path test = root.resolve("src/test/java/p/ATest.java");
    Files.createDirectories(test.getParent());
    Files.writeString(test, SWITCHY.replace("class A", "class ATest"));
    List<SourceFile> tests = new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(root.resolve("src/test/java")));
    Scope heard = new FullScope("test", whole(root).files(), tests);
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    assertEquals(0, engine.freeze(heard));
    Outcome run = engine.run(heard);
    assertTrue(run.green(), run.toString());
    assertTrue(run.fresh().isEmpty());
  }

  @Test
  void freezesThenCatchesOnlyWhatIsNewAndShrinksWhatWasFixed(@TempDir Path root) throws IOException {
    write(root, "A.java", SWITCHY);
    Path b = write(root, "B.java", CLEAN);
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    assertEquals(1, engine.freeze(whole(root)));
    assertTrue(store(root).exists());

    Outcome same = engine.run(whole(root));
    assertTrue(same.green(), same.toString());
    assertEquals(1, same.frozen());

    Files.writeString(b, SWITCHY.replace("class A", "class B"));
    Outcome worse = engine.run(whole(root));
    assertFalse(worse.green());
    assertEquals(1, worse.fresh().size());
    assertEquals("no-switch", worse.fresh().get(0).rule());
    assertEquals("src/main/java/p/B.java", worse.fresh().get(0).file());

    Files.writeString(b, CLEAN);
    write(root, "A.java", CLEAN.replace("class B", "class A"));
    Outcome better = engine.run(whole(root));
    assertTrue(better.fresh().isEmpty() && better.problems().isEmpty(), better.toString());
    assertEquals(1, better.solved());
    assertEquals(1, better.owed().size(), "a fix owes an autopsy");
    assertEquals(0, store(root).counted("no-switch", Narrowing.NEVER).frozen().total());
  }

  @Test
  void aFindingGoneWhileItsCodeStayedTheSameIsALooseningOnlyAPersonAccepts(@TempDir Path root) throws IOException {
    Path a = write(root, "A.java", SWITCHY);
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    Multiset switches = store(root).counted("no-switch", Narrowing.NEVER).frozen();
    switches.add("src/main/java/p/A.java|p.A.g(int)|switch(y)", 1);
    store(root).counted("no-switch", Narrowing.NEVER).write(switches);
    store(root).counted("no-package-cycles", Narrowing.NEVER)
        .write(Multiset.of(List.of("src/main/java/p/A.java|p|p -> q -> p")));

    Outcome loosened = engine.run(whole(root));
    assertTrue(loosened.fresh().isEmpty() && loosened.owed().isEmpty(), "a rule change owes no autopsy");
    assertEquals(1, loosened.problems().size(), loosened.toString());
    assertTrue(loosened.problems().get(0).startsWith("2 frozen finding(s) left the baseline"));
    assertEquals(List.of(new Waiting("baseline change", loosened.problems().get(0))), loosened.forPerson());
    assertFalse(engine.run(whole(root)).green(), "it stays red after the run that saw it");

    workspace.witness().accept();
    assertTrue(engine.run(whole(root)).green());
    Files.writeString(a, CLEAN.replace("class B", "class A"));
    Outcome fixed = engine.run(new PartialScope("quick", List.of(new SourceFile(root, a))));
    assertTrue(fixed.problems().isEmpty() && fixed.owed().size() == 1, fixed.toString());
  }

  @Test
  void aRuleGoneFromCercoAndChangedDefaultsWaitForAPerson(@TempDir Path root) throws IOException {
    write(root, "A.java", SWITCHY);
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    store(root).extendFrozen(List.of("no-goto"));
    store(root).counted("no-goto", Narrowing.NEVER).write(Multiset.of(List.of("src/main/java/p/A.java|p.A|goto")));
    Path self = root.resolve(".cerco/sealed/baseline/self");
    Files.writeString(self, Files.readString(self).replaceFirst("[0-9a-f]{64}\tdefaults", "0\tdefaults"));

    Outcome gone = engine.run(whole(root));
    assertTrue(gone.fresh().isEmpty() && gone.owed().isEmpty(), gone.toString());
    assertEquals(2, gone.problems().size(), gone.toString());
    assertTrue(gone.problems().get(0).contains("[no-goto]"));
    assertTrue(gone.problems().get(1).contains("defaults"));
    assertEquals(2, gone.forPerson().size(), gone.toString());

    workspace.witness().accept();
    assertTrue(engine.run(whole(root)).green());
    assertFalse(store(root).frozenRules().contains("no-goto"));
    assertEquals(0, store(root).counted("no-goto", Narrowing.NEVER).frozen().total());
  }

  @Test
  void aPartialScopeLeavesOtherFilesEntriesAlone(@TempDir Path root) throws IOException {
    Path a = write(root, "A.java", SWITCHY);
    write(root, "B.java", SWITCHY.replace("class A", "class B"));
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    Outcome partial = engine.run(new PartialScope("quick", List.of(new SourceFile(root, a))));
    assertTrue(partial.green());
    assertEquals(2, store(root).counted("no-switch", Narrowing.NEVER).frozen().total());
  }

  @Test
  void exemptionsApplyOnlyWhenSigned(@TempDir Path root) throws IOException {
    write(root, "A.java", CLEAN.replace("class B", "class A"));
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    write(root, "A.java", SWITCHY);
    Path yaml = root.resolve(".cerco/sealed/exemptions.yaml");
    Files.writeString(yaml, """
        exemptions:
          - rule: no-switch
            target: src/main/java/p/**
            reason: a reason that is certainly long enough to count
            category: migration
            until: 2027-01-01
        """);
    Outcome unsigned = engine.run(whole(root));
    assertFalse(unsigned.green());
    assertEquals(1, unsigned.fresh().size());
    assertTrue(unsigned.problems().get(0).contains("not approved"));
    assertEquals(List.of(new Waiting("unsigned exemptions or configuration", unsigned.problems().get(0))),
        unsigned.forPerson());

    String digest = new Digest(Files.readAllBytes(yaml)).hex();
    Approval.of(Optional.of(digest), Optional.empty(), "fernando", LocalDate.of(2026, 11, 9))
        .write(workspace.signing().approvalFile());
    Outcome signed = engine.run(whole(root));
    assertTrue(signed.green(), signed.toString());
    assertEquals(1, signed.exempted().size());
    assertTrue(signed.notes().get(0).contains("expires in"));
  }

  /** A signed exemptions.yaml with this entry, the code as given; what the full run says. */
  private Outcome signedExemption(Path root, String code, String limit) throws IOException {
    write(root, "A.java", CLEAN.replace("class B", "class A"));
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    write(root, "A.java", code);
    Path yaml = root.resolve(".cerco/sealed/exemptions.yaml");
    Files.writeString(yaml, """
        exemptions:
          - rule: no-switch
            target: src/main/java/p/**
            reason: a reason that is certainly long enough to count
            category: migration
        """ + "    " + limit + "\n");
    Approval.of(Optional.of(new Digest(Files.readAllBytes(yaml)).hex()), Optional.empty(), "fernando",
        LocalDate.of(2026, 11, 9)).write(workspace.signing().approvalFile());
    return engine.run(whole(root));
  }

  /** exemptions.yaml is sealed: what is wrong with an exemption only a person mends, so it waits for one. */
  @Test
  void anExemptionThatCoversNothingWaitsForAPerson(@TempDir Path root) throws IOException {
    Outcome stale = signedExemption(root, CLEAN.replace("class B", "class A"), "until: 2027-01-01");
    assertTrue(stale.problems().get(0).contains("covers nothing"), stale.problems().toString());
    assertEquals(List.of(new Waiting(Waiting.EXEMPTIONS, stale.problems().get(0))), stale.forPerson());
    assertTrue(stale.onlyAPersonCanClear(), stale.toString());
  }

  @Test
  void anExpiredExemptionWaitsForAPerson(@TempDir Path root) throws IOException {
    Outcome expired = signedExemption(root, SWITCHY, "until: 2026-11-01");
    assertTrue(expired.problems().get(0).contains("expired"), expired.problems().toString());
    assertEquals(List.of(new Waiting(Waiting.EXEMPTIONS, expired.problems().get(0))), expired.forPerson());
    assertTrue(expired.onlyAPersonCanClear(), expired.toString());
  }

  @Test
  void aNonDefaultConfigurationNeedsASignatureToo(@TempDir Path root) throws IOException {
    write(root, "A.java", CLEAN.replace("class B", "class A"));
    Settings loosened = new Settings(400, 40, Settings.DEFAULTS.utilitySuffixes(), Settings.DEFAULTS.factoryPrefixes(),
        Settings.DEFAULTS.generatedGlobs(), 10, false, List.of("no-switch"), true, List.of(), java.util.Optional.empty());
    Workspace workspace = new Workspace(new Layout(root), loosened, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    Outcome outcome = engine.run(whole(root));
    assertFalse(outcome.green());
    assertTrue(outcome.problems().get(0).contains("configuration"));
  }

  @Test
  void aRuleThatArrivesAfterTheFreezeIsFrozenByTheNextFullRunAndSkippedByPartialOnes(@TempDir Path root)
      throws IOException {
    Path a = write(root, "A.java", "package p; class A { Object f(Object o) { return (String) o; } }");
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    Files.writeString(root.resolve(".cerco/sealed/baseline/frozen"), "2026-11-01\nno-switch\n");
    Files.deleteIfExists(root.resolve(".cerco/sealed/baseline/no-cast.txt"));

    Outcome partial = engine.run(new PartialScope("quick", List.of(new SourceFile(root, a))));
    assertTrue(partial.green(), partial.toString());
    assertTrue(partial.notes().get(0).contains("skipped until a full run"));
    assertTrue(partial.notes().get(0).contains("no-cast"));

    Outcome full = engine.run(whole(root));
    assertTrue(full.green(), full.toString());
    assertTrue(full.noted("rule no-cast is new to this project"));
    assertEquals(1, store(root).counted("no-cast", Narrowing.NEVER).frozen().total());
    assertTrue(store(root).frozenRules().contains("no-cast"));
    assertEquals(Optional.of("2026-11-01"), store(root).frozenOn());

    Files.writeString(a, "package p; class A { Object f(Object o) { return (String) o; }"
        + " Object g(Object o) { return (Integer) o; } }");
    Outcome worse = engine.run(new PartialScope("quick", List.of(new SourceFile(root, a))));
    assertFalse(worse.green());
    assertEquals("no-cast", worse.fresh().get(0).rule());
  }

  @Test
  void aFullRunDropsTheEntriesOfFilesThatAreGoneAndAPartialOneKeepsThem(@TempDir Path root) throws IOException {
    Path a = write(root, "A.java", SWITCHY);
    Path b = write(root, "B.java", SWITCHY.replace("class A", "class B"));
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    assertEquals(2, store(root).counted("no-switch", Narrowing.NEVER).frozen().total());

    Files.delete(b);
    Outcome partial = engine.run(new PartialScope("quick", List.of(new SourceFile(root, a))));
    assertTrue(partial.green());
    assertEquals(0, partial.solved());
    assertEquals(2, store(root).counted("no-switch", Narrowing.NEVER).frozen().total());

    Outcome full = engine.run(whole(root));
    assertTrue(full.fresh().isEmpty() && full.problems().isEmpty(), full.toString());
    assertEquals(1, full.solved());
    assertEquals(0, full.owed().size(), "code that left the project owes no autopsy: nothing was fixed");
    assertEquals(1, full.frozen());
    assertEquals(1, store(root).counted("no-switch", Narrowing.NEVER).frozen().total());
    assertTrue(store(root).counted("no-switch", Narrowing.NEVER).frozen().keys().iterator().next()
        .startsWith("src/main/java/p/A.java"));
  }

  @Test
  void aFrozenPackageCycleThatShrinksStaysFrozenAndOwesNothing(@TempDir Path root) throws IOException {
    Path c = root.resolve("src/main/java/c/C.java");
    for (String[] unit : new String[][]{{"a", "A", "b.B"}, {"b", "B", "c.C"}, {"c", "C", "a.A"}}) {
      Path file = root.resolve("src/main/java/" + unit[0] + "/" + unit[1] + ".java");
      Files.createDirectories(file.getParent());
      Files.writeString(file, "package " + unit[0] + "; import " + unit[2] + "; class " + unit[1] + " { }");
    }
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    Files.writeString(root.resolve("src/main/java/b/B.java"), "package b; import a.A; class B { }");
    Files.delete(c);
    Outcome shrunk = engine.run(whole(root));
    assertTrue(shrunk.fresh().isEmpty() && shrunk.owed().isEmpty(), shrunk.toString());
  }

  @Test
  void aProjectFindingThatLosesItsEvidenceWithFilesThatLeftOwesNothing(@TempDir Path root) throws IOException {
    write(root, "A.java", "package p; class A { int sides() { return 0; } }");
    write(root, "B.java", "package p; class B { int sides() { return 0; } }");
    Path c = write(root, "C.java", "package p; class C { int sides() { return 0; } }");
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    assertTrue(store(root).counted("no-cloned-methods", Narrowing.NEVER).frozen().total() > 0);
    Files.delete(c);
    Outcome left = engine.run(whole(root));
    assertTrue(left.fresh().isEmpty() && left.owed().isEmpty(), left.toString());
  }

  @Test
  void aSignedExemptionReleasesTheFrozenFindingsItCoversFromTheBaseline(@TempDir Path root) throws IOException {
    write(root, "A.java", SWITCHY);
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    engine.freeze(whole(root));
    Path yaml = root.resolve(".cerco/sealed/exemptions.yaml");
    Files.writeString(yaml, """
        exemptions:
          - rule: no-switch
            target: src/main/java/p/A.java
            reason: a human decided the switch stays here, and said so
            category: decision
            budget: 1
        """);
    String digest = new Digest(Files.readAllBytes(yaml)).hex();
    Approval.of(Optional.of(digest), Optional.empty(), "fernando", LocalDate.of(2026, 11, 9))
        .write(workspace.signing().approvalFile());

    Outcome full = engine.run(whole(root));
    assertTrue(full.green(), full.toString());
    assertEquals(1, full.exempted().size());
    assertEquals(0, full.frozen());
    assertEquals(0, store(root).counted("no-switch", Narrowing.NEVER).frozen().total());

    Outcome again = engine.run(whole(root));
    assertTrue(again.green(), again.toString());
    assertEquals(1, again.exempted().size());
  }

  private String withMethods(int count) {
    StringBuilder methods = new StringBuilder("package p; class Wide { private int kept;");
    for (int i = 0; i < count; i++) {
      methods.append(" int m").append(i).append("() { return kept + ").append(i).append("; }");
    }
    return methods.append(" }").toString();
  }

  @Test
  void aProjectCeilingIsLoweredOnlyByAFullRun(@TempDir Path root) throws IOException {
    Path wide = write(root, "Wide.java", withMethods(63));
    Engine engine = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock).engine();
    engine.freeze(whole(root));
    assertEquals(Map.of("src/main/java/p/Wide.java|p.Wide", 63), store(root).ceilinged("type-methods", 60).frozen());
    Files.writeString(wide, withMethods(61));
    Outcome partial = engine.run(new PartialScope("quick", List.of(new SourceFile(root, wide))));
    assertTrue(partial.green(), partial.toString());
    assertEquals(Map.of("src/main/java/p/Wide.java|p.Wide", 63), store(root).ceilinged("type-methods", 60).frozen());
    Outcome full = engine.run(whole(root));
    assertTrue(full.green(), full.toString());
    assertEquals(Map.of("src/main/java/p/Wide.java|p.Wide", 61), store(root).ceilinged("type-methods", 60).frozen());
  }

  private String longAndWide(int methods) {
    return withMethods(methods).replace(" int m0() { return kept + 0; }",
        " int m0() { " + "kept++; ".repeat(17) + "return kept; }");
  }

  @Test
  void rulesTheBaselineDoesNotListWaitForAFullRunAndThenHold(@TempDir Path root) throws IOException {
    Path wide = write(root, "Wide.java", longAndWide(62));
    Engine engine = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock).engine();
    engine.freeze(whole(root));
    store(root).unfreeze(List.of("method-statements", "type-methods"));
    Outcome quick = engine.run(new PartialScope("quick", List.of(new SourceFile(root, wide))));
    assertTrue(quick.green(), quick.toString());
    assertTrue(quick.notes().stream().anyMatch(note -> note.contains("skipped until a full run")
        && note.contains("method-statements")), quick.notes().toString());
    Outcome full = engine.run(whole(root));
    assertTrue(full.green(), full.toString());
    assertEquals(Map.of("src/main/java/p/Wide.java|p.Wide", 62), store(root).ceilinged("type-methods", 60).frozen());
    assertEquals(1, store(root).ceilinged("method-statements", 15).frozen().size());
    Files.writeString(wide, longAndWide(63));
    Outcome grown = engine.run(whole(root));
    assertFalse(grown.green());
    assertEquals(List.of("type-methods"), grown.fresh().stream().map(Finding::rule).toList(), grown.toString());
  }
}
