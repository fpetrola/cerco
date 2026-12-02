package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.engine.FullScope;
import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.PartialScope;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.exemptions.Approval;
import com.fpetrola.cerco.model.Digest;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.report.ConsoleReport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The workspace over a small project of two modules, one step after another as a project lives them: frozen, green, a
 * new finding, a fix that owes an autopsy, a run over one file, a file moved to another module with its ceiling, a
 * rule that arrives after the freeze, the autopsy filed, a signed exemption, a file deleted. After each step, the
 * whole .cerco tree and the console report: what every later phase of the refactor must leave as it is.
 */
class EngineScenarioGoldenTest {
  private static final String SWITCHY = "package p;\nclass A {\n  int f(int x) {\n    switch (x) { default: return 1; }"
      + "\n  }\n}\n";
  private static final String CLEAN = "package p;\nclass A {\n  int f(int x) {\n    return x;\n  }\n}\n";
  private static final String CAST = "package p;\nclass C {\n  Object f(Object o) {\n    return (String) o;\n  }\n}\n";
  private static final String CAUSE = "The value x stood for a kind of thing that the model never had as a type, so "
      + "every place that needed to behave differently per kind asked the integer what it was instead of asking an "
      + "object to do it.";
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-09T00:00:00Z"), ZoneOffset.UTC);
  private Path root;
  private final StringBuilder out = new StringBuilder();

  private Path write(String name, String code) throws IOException {
    return new ScratchProject(root).write(name, code);
  }

  private Workspace workspace() {
    return new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
  }

  private List<SourceFile> under(String... sourceRoots) {
    return new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(sourceRoots).stream().map(root::resolve).toList());
  }

  private Scope whole() {
    return new FullScope("reactor", under("src/main/java", "m2/src/main/java"), under("src/test/java"));
  }

  private Scope only(Path file) {
    return new PartialScope("quick", List.of(new SourceFile(root, file)));
  }

  /** A class longer than the file ceiling, with one method longer than the method ceiling. */
  private String big() {
    String lines = IntStream.rangeClosed(1, 45).mapToObj(n -> "    total += " + n + ";\n").collect(Collectors.joining());
    String fields = IntStream.rangeClosed(1, 380).mapToObj(n -> "  int field" + n + ";\n")
        .collect(Collectors.joining());
    return "package p;\nclass Big {\n" + fields + "  int sum() {\n    int total = 0;\n" + lines
        + "    return total;\n  }\n}\n";
  }

  private void step(String name, Workspace workspace, Outcome outcome) {
    String report = new ConsoleReport(workspace.rules(), workspace.modelsByRule()).render(outcome)
        .replaceAll(", \\d+ ms\\)", ", <millis> ms)");
    out.append("################ ").append(name).append("\n--- report\n").append(report)
        .append("--- awaiting signature: ").append(outcome.awaitingSignature().size()).append('\n')
        .append("--- tree\n").append(new TreeText(root).text());
  }

  private String filled(String form) {
    return form.substring(0, form.indexOf("## Cause")) + "## Cause\n\n" + CAUSE
        + "\n\nmodel: variation-as-data\n\n## Context\n\n"
        + "- src/main/java/p/A.java:3 the method that switched\n- src/main/java/p/B.java:3 where x comes from\n\n"
        + "## Same cause elsewhere\n\n- src/main/java/p/B.java:4 the same integer travels on\n\n"
        + "## Principle\n\nPolymorphism over type tests: an object does what its kind does.\n\n"
        + "## Candidate rule\n\ncovered-by: no-switch\nWhat the rule told about the switch was that x is a kind "
        + "without a type and asked for the type that does what its kind does; following that was the whole fix, "
        + "nothing else was missing.\n";
  }

  @Test
  void aProjectLivedStepByStep(@TempDir Path temp) throws IOException {
    root = temp;
    Path a = write("src/main/java/p/A.java", SWITCHY);
    Path b = write("src/main/java/p/B.java", CLEAN.replace("class A", "class B"));
    Path c = write("src/main/java/p/C.java", CAST);
    Path big = write("src/main/java/p/Big.java", big());
    write("src/test/java/p/ATest.java", "package p;\nclass ATest {\n  void t() {\n    new A().f(1);\n  }\n}\n");

    Workspace workspace = workspace();
    int frozen = workspace.engine().freeze(whole());
    out.append("################ freeze\n--- frozen: ").append(frozen).append('\n').append("--- tree\n")
        .append(new TreeText(root).text());

    workspace = workspace();
    step("a full run, nothing changed", workspace, workspace.engine().run(whole()));

    write("src/main/java/p/B.java", SWITCHY.replace("class A", "class B"));
    workspace = workspace();
    step("a new finding", workspace, workspace.engine().run(whole()));

    write("src/main/java/p/B.java", CLEAN.replace("class A", "class B"));
    write("src/main/java/p/A.java", CLEAN);
    workspace = workspace();
    step("a frozen finding fixed", workspace, workspace.engine().run(whole()));

    workspace = workspace();
    step("a run over the fixed file", workspace, workspace.engine().run(only(a)));

    Files.delete(big);
    write("m2/src/main/java/p/Big.java", big());
    workspace = workspace();
    step("a file moved to another module, its ceilings with it", workspace, workspace.engine().run(whole()));

    Path frozenFile = root.resolve(".cerco/sealed/baseline/frozen");
    Files.writeString(frozenFile, Files.readString(frozenFile).replace("no-cast\n", ""));
    Files.delete(root.resolve(".cerco/sealed/baseline/no-cast.txt"));
    workspace = workspace();
    step("a rule that arrived after the freeze, over one file", workspace, workspace.engine().run(only(c)));
    workspace = workspace();
    step("a rule that arrived after the freeze, over the project", workspace, workspace.engine().run(whole()));

    Path form = root.resolve(".cerco/autopsies/pending/2026-11-09-no-switch.md");
    Files.writeString(form, filled(Files.readString(form)));
    workspace = workspace();
    step("the autopsy filled", workspace, workspace.engine().run(whole()));

    write("src/main/java/p/B.java", SWITCHY.replace("class A", "class B"));
    Path yaml = write(".cerco/sealed/exemptions.yaml", """
        exemptions:
          - rule: no-switch
            target: src/main/java/p/B.java
            reason: a human decided the switch stays here, and said so
            category: decision
            until: 2027-01-01
        """);
    workspace = workspace();
    step("an exemption not signed", workspace, workspace.engine().run(whole()));
    Approval.of(Optional.of(new Digest(Files.readAllBytes(yaml)).hex()), Optional.empty(), "a person",
        LocalDate.of(2026, 11, 9)).write(workspace.signing().approvalFile());
    workspace = workspace();
    step("the exemption signed", workspace, workspace.engine().run(whole()));

    Files.delete(c);
    workspace = workspace();
    step("a file deleted", workspace, workspace.engine().run(whole()));

    new Golden().assertMatches("engine/scenario.txt", out.toString().replace(root.toString(), "<root>"));
  }
}
