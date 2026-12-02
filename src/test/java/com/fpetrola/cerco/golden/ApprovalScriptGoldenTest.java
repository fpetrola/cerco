package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.approval.ApprovalRefused;
import com.fpetrola.cerco.approval.ApprovalSession;
import com.fpetrola.cerco.approval.Ballot;
import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.engine.FullScope;
import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.report.ConsoleReport;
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

/**
 * The script of `mvn cerco:approve` without Maven: the ApprovalSession the mojo runs, on a terminal that answers
 * as told. A person signs everything there is to sign at once: exemptions, a
 * configuration that is not the default, findings a rule stopped seeing, an autopsy that says no rule could catch its
 * case, and a complete surface proposal. What it pins is what the console says and what .cerco holds afterwards. Until
 * F12 this test held a copy of the mojo's script; the goldens were made with it and the session gives the same.
 * <p>
 * Where the mojo asks the world, the test answers: the terminal is there, the person types the answer given, the
 * approver is "a person" (the mojo reads GIT_AUTHOR_NAME or user.name) and the day is the clock's (the mojo hands
 * the system clock). The prompt is written with the answer after it, as the terminal shows it.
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

  /** The person at the terminal: what approve shows them, and the answer they type at the prompt. */
  private static final class Terminal implements Ballot {
    private final StringBuilder said = new StringBuilder();
    private final String answer;

    Terminal(String answer) {
      this.answer = answer;
    }

    @Override
    public void show(String text) {
      said.append(text);
    }

    @Override
    public String answer(String prompt) {
      said.append(prompt).append(answer).append('\n');
      return answer;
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
      new ApprovalSession(new Workspace(new Layout(root), sealing, "1.0", clock), new Layout(root), clock)
          .approve(this::reactor, console, APPROVER);
      ending = "--- approved\n";
    } catch (ApprovalRefused refused) {
      ending = "--- refused: " + refused.getMessage() + "\n";
    }
    return "--- console\n" + console.said + ending;
  }

  private String after() {
    Workspace workspace = new Workspace(new Layout(root), sealing, "1.0", clock);
    Outcome next = workspace.engine().run(reactor());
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

  /**
   * A proposal a run wrote and nobody completed: approve says it is not signing it, lists what the form lacks, and
   * leaves the seal as it is while it signs the rest.
   */
  @Test
  void aProposalThatIsNotCompleteIsShownAndLeftUnsigned(@TempDir Path temp) throws IOException {
    root = temp;
    write("src/main/java/p/Shown.java", SHOWN);
    new Workspace(new Layout(root), sealing, "1.0", clock).engine().freeze(reactor());
    new Workspace(new Layout(root), sealing, "1.0", clock).engine().run(reactor());
    write("src/main/java/p/Shown.java", SHOWN.replace("text);", "text);\n  void hide();"));
    new Workspace(new Layout(root), sealing, "1.0", clock).engine().run(reactor());
    String text = signing("yes") + after();
    new Golden().assertMatches("approval/incomplete.txt", text.replace(root.toString(), "<root>"));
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
