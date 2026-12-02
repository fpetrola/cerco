package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.autopsy.AutopsyDesk;
import com.fpetrola.cerco.autopsy.Owed;
import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.baseline.Multiset;
import com.fpetrola.cerco.engine.Engine;
import com.fpetrola.cerco.engine.FullScope;
import com.fpetrola.cerco.engine.PartialScope;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.exemptions.Approval;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Narrowing;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.surface.Exposure;
import com.fpetrola.cerco.surface.Member;
import com.fpetrola.cerco.surface.MemberKind;
import com.fpetrola.cerco.surface.ModulePath;
import com.fpetrola.cerco.surface.Openness;
import com.fpetrola.cerco.surface.Proposal;
import com.fpetrola.cerco.surface.Seal;
import com.fpetrola.cerco.surface.Signature;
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
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * What cerco writes to disk, byte for byte: the baseline counted and of ceilings, the freeze, the witness records,
 * the approval, the seal and its signed proposals, the autopsy owed and its form, and the fingerprint of the
 * configuration that the approval signs. The existing unit tests read these back; these pin their bytes.
 */
class DiskFormatsGoldenTest {
  private static final String SWITCHY = "package p; class A { int f(int x) { switch (x) { default: return 1; } } }";
  private static final String CLEAN = "package p; class B { int f(int x) { return x; } }";
  private static final LocalDate DAY = LocalDate.of(2026, 11, 9);
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-09T00:00:00Z"), ZoneOffset.UTC);

  @Test
  void theBaselineCountedAndOfCeilingsAndTheFreeze(@TempDir Path root) {
    BaselineStore store = new BaselineStore(new Layout(root).baseline());
    StringBuilder out = new StringBuilder();
    store.markFrozen(DAY, List.of("no-switch", "file-length", "no-cast"));
    store.counted("no-switch", Narrowing.NEVER).write(Multiset.of(List.of(
        "src/main/java/p/B.java|p.B.f(int)|switch(x)", "src/main/java/p/A.java|p.A.f(int)|switch(x)",
        "src/main/java/p/A.java|p.A.f(int)|switch(x)", "src/main/java/p/A.java|p.A.g()|switch(y) with spaces")));
    store.counted("no-cast", Narrowing.NEVER)
        .write(Multiset.of(List.of("src/main/java/p/A.java|p.A.f(Object)|(String) o")));
    store.ceilinged("file-length", 400).write(Map.of("src/main/java/p/Z.java", 512, "src/main/java/p/A.java", 401));
    store.ceilinged("method-length", 40).write(Map.of("src/main/java/p/A.java|p.A.f(int)", 41));
    out.append("--- written\n").append(new TreeText(root).text());
    store.extendFrozen(List.of("method-length", "a-first-rule"));
    store.counted("no-cast", Narrowing.NEVER).write(new Multiset());
    store.ceilinged("method-length", 40).write(Map.of());
    store.writeLines("loosened", List.of("no-switch\tsrc/main/java/p/A.java|x", "no-cast\tsrc/main/java/p/B.java|y"));
    out.append("--- extended, two emptied, a list written\n").append(new TreeText(root).text());
    store.unfreeze(List.of("no-switch"));
    store.writeLines("loosened", List.of());
    out.append("--- unfrozen, the list emptied\n").append(new TreeText(root).text());
    new Golden().assertMatches("formats/baseline.txt", out.toString());
  }

  private Path write(Path root, String name, String code) throws IOException {
    Path file = root.resolve("src/main/java/p").resolve(name);
    Files.createDirectories(file.getParent());
    Files.writeString(file, code);
    return file;
  }

  private Scope whole(Path root) {
    return new FullScope("test", new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(root.resolve("src/main/java"))));
  }

  @Test
  void theWitnessRecordsDigestsItselfAndWhatWasLoosened(@TempDir Path root) throws IOException {
    Path a = write(root, "A.java", SWITCHY);
    Path b = write(root, "B.java", CLEAN);
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Engine engine = workspace.engine();
    StringBuilder out = new StringBuilder();
    engine.freeze(whole(root));
    out.append("--- frozen\n").append(new TreeText(root).text());
    Files.writeString(b, CLEAN.replace("return x;", "return x + 1;"));
    engine.run(new PartialScope("quick", List.of(new SourceFile(root, b))));
    out.append("--- a run over one file\n").append(new TreeText(root).text());
    Files.writeString(a, SWITCHY.replace("class A", "@javax.annotation.processing.Generated(\"tool\") class A"));
    engine.run(whole(root));
    out.append("--- a frozen file marked generated\n").append(new TreeText(root).text());
    workspace.witness().accept();
    out.append("--- a person accepted it\n").append(new TreeText(root).text());
    new Golden().assertMatches("formats/witness.txt", out.toString());
  }

  @Test
  void theApprovalWithAndWithoutTheConfiguration(@TempDir Path root) {
    Layout layout = new Layout(root);
    StringBuilder out = new StringBuilder();
    Approval.of(Optional.of("e".repeat(64)), Optional.empty(), "a person", DAY).write(layout.approved());
    out.append("--- exemptions only\n").append(new TreeText(root).text());
    Approval.of(Optional.of("e".repeat(64)), Optional.of("c".repeat(64)), "a person", DAY).write(layout.approved());
    out.append("--- exemptions and configuration\n").append(new TreeText(root).text());
    Approval.of(Optional.empty(), Optional.empty(), "someone", DAY).write(layout.approved());
    out.append("--- neither\n").append(new TreeText(root).text());
    new Golden().assertMatches("formats/approved.txt", out.toString());
  }

  private Member member(String signature, String file) {
    return new Member(new Signature(signature), new Exposure(Openness.PUBLIC, MemberKind.PROMISE), Set.of(),
        new com.fpetrola.cerco.model.Where(file, 1, signature));
  }

  private Finding unsigned(String file, String signature) {
    return new Finding("sealed-surface", file, 1, Key.of(file, signature), signature + " is not in the sealed surface");
  }

  @Test
  void theSealOfTheRootAndOfNamedModulesAndItsSignedProposals(@TempDir Path root) throws IOException {
    Seal seal = new Seal(new Layout(root).seal());
    String shown = "src/main/java/p/Shown.java";
    String other = "m2/src/main/java/q/Other.java";
    String core = "lib/core/src/main/java/r/Core.java";
    List<Member> rootOffers = List.of(member("p.Shown interface", shown), member("p.Shown#show(String): void", shown),
        member("<T extends java.util.List<String>> p.Shown#held(java.util.function.Supplier<T>): T", shown));
    List<Member> coreOffers = List.of(member("r.Core class", core), member("r.Core#<init>(int)", core),
        member("r.Core#MAX: int", core));
    StringBuilder out = new StringBuilder();
    var adoption = seal.adoption().orElseThrow();
    adoption.adopt(ModulePath.ROOT, rootOffers);
    adoption.adopt(new ModulePath("m2"), List.of());
    adoption.adopt(new ModulePath("lib/core"), coreOffers);
    seal.unsigned(ModulePath.ROOT, rootOffers);
    out.append("--- adopted\n").append(new TreeText(root).text());
    seal.shrink(new ModulePath("lib/core"), coreOffers.subList(0, 2));
    out.append("--- shrunk\n").append(new TreeText(root).text());
    Proposal proposal = new Proposal(new Layout(root), seal);
    List<Finding> grown = List.of(unsigned(shown, "p.Shown#hide(): void"), unsigned(other, "q.Other class"),
        unsigned(other, "q.Other#go(): void"));
    proposal.settle(grown);
    out.append("--- proposed\n").append(new TreeText(root).text());
    Path pending = new Layout(root).proposal();
    Files.writeString(pending, Files.readString(pending)
        .replaceFirst("(## Need\\n\\n)<!--.*?-->", "$1A need, said in a few words.")
        .replaceFirst("(## Removes\\n\\n)<!--.*?-->", "$1none"));
    proposal.settle(grown);
    out.append("--- proposed again, keeping what the agent wrote\n").append(new TreeText(root).text());
    proposal.sign(grown, "a person", DAY);
    out.append("--- signed\n").append(new TreeText(root).text());
    proposal.settle(List.of(unsigned(core, "r.Core#twice(): void")));
    proposal.sign(List.of(unsigned(core, "r.Core#twice(): void")), "another person", DAY.plusDays(1));
    out.append("--- signed again\n").append(new TreeText(root).text());
    new Golden().assertMatches("formats/seal.txt", out.toString());
  }

  @Test
  void theAutopsyOwedItsLedgerAndItsForm(@TempDir Path root) throws IOException {
    write(root, "A.java", CLEAN.replace("class B", "class A"));
    AutopsyDesk autopsies = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock).autopsies();
    StringBuilder out = new StringBuilder();
    autopsies.owe(List.of(new Solved("no-switch", List.of("src/main/java/p/A.java|p.A.f(int)|switch(x)")),
        new Solved("no-cast", List.of()), new Solved("file-length", List.of("src/main/java/p/A.java"))), DAY);
    out.append("--- owed\n").append(new TreeText(root).text());
    autopsies.owe(List.of(new Solved("no-switch", List.of("src/main/java/p/B.java|p.B.g()|switch(y)"))),
        DAY.plusDays(1));
    Files.delete(root.resolve(".cerco/autopsies/pending/2026-11-09-file-length.md"));
    out.append("--- a second fix of the same rule joins it, a form deleted\n").append(new TreeText(root).text());
    AutopsyDesk.Settled settled = autopsies.settle();
    out.append("--- settled: the deleted form is back\n").append(new TreeText(root).text());
    out.append("--- what the report says of each\n");
    settled.owed().stream().map(Owed::told).forEach(out::append);
    out.append("awaiting: ").append(settled.awaiting()).append('\n');
    new Golden().assertMatches("formats/autopsy.txt", out.toString());
  }

  @Test
  void theFingerprintAndTheDigestOfTheConfiguration(@TempDir Path root) {
    Settings tuned = new Settings(200, 20, List.of("Util"), List.of("of", "make"), List.of("**/gen/**"), 3, true,
        List.of("no-switch", "no-cast"), false, List.of("a-declined-rule"), Optional.of("promises"));
    Settings onlyOne = new Settings(400, 40, Settings.DEFAULTS.utilitySuffixes(), Settings.DEFAULTS.factoryPrefixes(),
        Settings.DEFAULTS.generatedGlobs(), 10, false, List.of(), true, List.of(), Optional.of("public"));
    StringBuilder out = new StringBuilder();
    for (Map.Entry<String, Settings> one : List.of(Map.entry("defaults", Settings.DEFAULTS), Map.entry("tuned", tuned),
        Map.entry("sealed", onlyOne))) {
      out.append(one.getKey()).append("\n  isDefault: ").append(one.getValue().isDefault())
          .append("\n  fingerprint: ").append(one.getValue().fingerprint())
          .append("\n  configDigest: ").append(new Workspace(new Layout(root), one.getValue(), "1.0", clock).signing().configDigest())
          .append('\n');
    }
    new Golden().assertMatches("formats/fingerprint.txt", out.toString());
  }
}
