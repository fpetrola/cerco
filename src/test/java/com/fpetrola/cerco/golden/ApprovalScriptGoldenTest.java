package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.engine.Engine;
import com.fpetrola.cerco.engine.FullScope;
import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.exemptions.Approval;
import com.fpetrola.cerco.exemptions.Loaded;
import com.fpetrola.cerco.form.MarkdownForm;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.report.ConsoleReport;
import com.fpetrola.cerco.surface.Proposal;
import com.fpetrola.cerco.surface.Seal;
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

/**
 * The script of `mvn cerco:approve` without Maven: the same objects as ApproveMojo.run, called in the same order,
 * printing the same lines with the same formats. A person signs everything there is to sign at once: exemptions, a
 * configuration that is not the default, findings a rule stopped seeing, an autopsy that says no rule could catch its
 * case, and a complete surface proposal. What it pins is what the console says and what .cerco holds afterwards; F12
 * moves this script to ApprovalSession, and this test then calls it and must give the same.
 * <p>
 * Where the mojo asks the world, the test answers: the terminal is there, the person types the answer given, the
 * approver is "a person" (the mojo reads GIT_AUTHOR_NAME or user.name) and the day is the clock's (the mojo uses
 * LocalDate.now()). The prompt is written with the answer after it, as the terminal shows it.
 */
class ApprovalScriptGoldenTest {
  private static final String SWITCHY = "package p;\nclass A {\n  int f(int x) {\n    switch (x) { default: return 1; }"
      + "\n  }\n}\n";
  private static final String CAST = "package p;\nclass C {\n  Object f(Object o) {\n    return (String) o;\n  }\n}\n";
  private static final String SHOWN = "package p;\npublic interface Shown {\n  void show(String text);\n}\n";
  private static final String CAUSE = "The object came in as Object because the caller had no type to say what it "
      + "really carried, so the method had to cast it back to the text it always was, and every caller paid for it.";
  private static final String NONE = "none: the shape is a choice of the hardware being emulated, read off a manual "
      + "page, and nothing in the code tells it from a choice of the programmer.";
  private static final String APPROVER = "a person";
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-13T00:00:00Z"), ZoneOffset.UTC);
  private final Settings sealing = new Settings(400, 40, Settings.DEFAULTS.utilitySuffixes(),
      Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), 10, false, List.of(), true, List.of(),
      Optional.of("public"));
  private Path root;

  /** What the mojo says to the person, and the failure it ends with when it ends with one. */
  private static final class Terminal {
    private final StringBuilder said = new StringBuilder();
    private final String answer;

    Terminal(String answer) {
      this.answer = answer;
    }

    void printf(String format, Object... args) {
      said.append(String.format(format, args));
    }

    String readLine(String prompt) {
      said.append(prompt).append(answer).append('\n');
      return answer;
    }
  }

  /** The MojoFailureException the mojo would throw. */
  private static final class Refused extends Exception {
    Refused(String message) {
      super(message);
    }
  }

  private Path write(String name, String code) throws IOException {
    return new ScratchProject(root).write(name, code);
  }

  private Scope reactor() {
    SourceTree sources = new SourceTree(root, sealing.generatedGlobs());
    List<SourceFile> tests = sources.under(List.of(root.resolve("src/test/java")));
    return new FullScope("reactor", sources.under(List.of(root.resolve("src/main/java"))), tests);
  }

  // ---- ApproveMojo.run, step by step; keep it in the order and with the formats of the mojo ----

  private void approve(Terminal console) throws Refused {
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    Engine engine = workspace.engine();
    Loaded loaded = workspace.signing().load();
    if (!loaded.problems().isEmpty()) {
      throw new Refused("cerco: the exemptions cannot be approved as they are:\n  - "
          + String.join("\n  - ", loaded.problems()));
    }
    console.printf("%ncerco: you are about to sign%n");
    loaded.exemptions().forEach(exemption -> console.printf("  %s%n", exemption.describe()));
    if (loaded.exemptions().isEmpty()) {
      console.printf("  (no exemptions)%n");
    }
    console.printf("  configuration: %s%n", sealing.isDefault() ? "defaults" : sealing.fingerprint());
    workspace.witness().problems().forEach(problem -> console.printf("  and accept: %s%n", problem));
    List<String> awaiting = workspace.autopsies().settle().awaiting();
    awaiting.forEach(id -> console.printf("  and file, as no rule could catch it: .cerco/autopsies/pending/%s.md%n", id));
    Seal seal = new Seal(new Layout(root).seal());
    List<Finding> unsigned = surfaceToSign(engine, console, seal);
    String answer = Optional.ofNullable(console.readLine("Type 'yes' to approve: ")).orElse("");
    if (!answer.strip().equalsIgnoreCase("yes")) {
      throw new Refused("cerco: not approved, nothing was written to " + workspace.signing().approvalFile()
          + " (the answer has to be exactly 'yes')");
    }
    LocalDate today = LocalDate.now(clock);
    Approval.of(loaded.digest(), Optional.of(workspace.signing().configDigest()).filter(digest -> !sealing.isDefault()),
        APPROVER, today)
        .write(workspace.signing().approvalFile());
    workspace.witness().accept();
    workspace.autopsies().accept(awaiting);
    if (!unsigned.isEmpty()) {
      new Proposal(new Layout(root), seal).sign(unsigned, APPROVER, today);
    }
    console.printf("cerco: approved and recorded in %s; commit it%n", workspace.signing().approvalFile());
  }

  private List<Finding> surfaceToSign(Engine engine, Terminal console, Seal seal) throws Refused {
    List<Finding> unsigned = engine.run(reactor()).awaitingSignature();
    if (!unsigned.isEmpty()) {
      console.printf("  and grow the sealed surface, as .cerco/surface/pending/proposal.md asks:%n%s%n",
          MarkdownForm.parse(proposalText()).withoutGuidance());
    }
    if (unsigned.isEmpty() && Files.isRegularFile(new Layout(root).proposal())) {
      console.printf("  but not .cerco/surface/pending/proposal.md, which is not complete; the seal stays as it is:%n");
      new Proposal(new Layout(root), seal).missing().forEach(item -> console.printf("    - %s%n", item));
    }
    seal.dropped().forEach(gone -> console.printf("  noting what left the seal since the last signature: %s%n", gone));
    return unsigned;
  }

  private String proposalText() throws Refused {
    try {
      return Files.readString(new Layout(root).proposal());
    } catch (IOException e) {
      throw new Refused("cerco: could not read .cerco/surface/pending/proposal.md");
    }
  }

  // ---- the project a person comes to sign ----

  private String filled(String form) {
    return form.substring(0, form.indexOf("## Cause")) + "## Cause\n\n" + CAUSE
        + "\n\nmodel: value-without-a-type\n\n## Context\n\n"
        + "- src/main/java/p/C.java:3 the method that cast\n- src/main/java/p/A.java:3 where the value comes from\n\n"
        + "## Same cause elsewhere\n\nnone, looked at every caller of C.f and at the other methods of the package\n\n"
        + "## Principle\n\nA value travels with its type: nobody has to ask again what it is.\n\n"
        + "## Candidate rule\n\n" + NONE + "\n";
  }

  /** Everything at once waits for the person: exemptions, configuration, loosened, a `none:` autopsy, the surface. */
  private void everythingToSign() throws IOException {
    Path a = write("src/main/java/p/A.java", SWITCHY);
    Path c = write("src/main/java/p/C.java", CAST);
    write("src/main/java/p/Shown.java", SHOWN);
    write("src/main/java/p/B.java", "package p;\nclass B {\n  int g(int y) {\n    return y;\n  }\n}\n");
    new Workspace(new Layout(root), sealing, "1.0", clock).engine().freeze(reactor());
    new Workspace(new Layout(root), sealing, "1.0", clock).engine().run(reactor());

    Files.writeString(c, CAST.replace("Object f(Object o)", "String f(String o)").replace("(String) o", "o"));
    new Workspace(new Layout(root), sealing, "1.0", clock).engine().run(reactor());
    Path form = root.resolve(".cerco/autopsies/pending/2026-11-13-no-cast.md");
    Files.writeString(form, filled(Files.readString(form)));

    Files.writeString(a, SWITCHY.replace("class A", "@javax.annotation.processing.Generated(\"tool\") class A"));
    write("src/main/java/p/B.java", "package p;\nclass B {\n  int g(int y) {\n    switch (y) { default: return 2; }\n"
        + "  }\n}\n");
    write(".cerco/sealed/exemptions.yaml", """
        exemptions:
          - rule: no-switch
            target: src/main/java/p/B.java
            reason: a human decided the switch stays here, and said so
            category: decision
            until: 2027-01-01
        """);

    write("src/main/java/p/Shown.java", SHOWN.replace("text);", "text);\n  void hide();"));
    new Workspace(new Layout(root), sealing, "1.0", clock).engine().run(reactor());
    write("src/test/java/p/ShownContract.java", "package p;\nabstract class ShownContract {\n  void hidden(Shown shown) "
        + "{\n    shown.hide();\n  }\n}\n");
    Path proposal = root.resolve(".cerco/surface/pending/proposal.md");
    Files.writeString(proposal, Files.readString(proposal)
        .replaceFirst("(## Need\\n\\n)<!--.*?-->", "$1" + "A view has to take its text away again when the data it "
            + "shows is gone, and nothing sealed can do that: show only puts text in, so the empty view would keep the "
            + "last value it was given.")
        .replaceFirst("(## Considered\\n\\n)<!--.*?-->", "$1p.Shown#show with an empty text: it reads as data.")
        .replaceFirst("(## Removes\\n\\n)<!--.*?-->", "$1none")
        .replaceFirst("(## Contract\\n\\n)<!--.*?-->", "$1src/test/java/p/ShownContract.java"));
  }

  private String signing(String answer) {
    Terminal console = new Terminal(answer);
    String ending;
    try {
      approve(console);
      ending = "--- approved\n";
    } catch (Refused refused) {
      ending = "--- refused: " + refused.getMessage() + "\n";
    }
    return "--- console\n" + console.said + ending;
  }

  private String after() {
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    Engine engine = workspace.engine();
    Outcome next = engine.run(reactor());
    return "--- the next run\n" + new ConsoleReport(workspace.rules(), workspace.autopsies().modelsByRule()).render(next)
        .replaceAll(", \\d+ ms\\)", ", <millis> ms)") + "--- tree\n" + new TreeText(root).text();
  }

  @Test
  void aPersonSignsEverythingThatWaitsForThem(@TempDir Path temp) throws IOException {
    root = temp;
    everythingToSign();
    String text = "--- before\n" + new TreeText(root).text() + signing("yes") + after();
    new Golden().assertMatches("approval/yes.txt", text.replace(root.toString(), "<root>"));
  }

  @Test
  void anAnswerOtherThanYesWritesNoSignature(@TempDir Path temp) throws IOException {
    root = temp;
    everythingToSign();
    String text = signing("no") + after();
    new Golden().assertMatches("approval/no.txt", text.replace(root.toString(), "<root>"));
  }

  @Test
  void exemptionsThatDoNotLoadCannotBeSigned(@TempDir Path temp) throws IOException {
    root = temp;
    write("src/main/java/p/A.java", SWITCHY);
    write(".cerco/sealed/exemptions.yaml", """
        exemptions:
          - rule: no-such-rule
            target: src/main/java/p/A.java
            category: decision
        """);
    String text = signing("yes") + "--- tree\n" + new TreeText(root).text();
    new Golden().assertMatches("approval/refused.txt", text.replace(root.toString(), "<root>"));
  }
}
