package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Engine;
import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.exemptions.Approval;
import com.fpetrola.cerco.model.Digest;
import com.fpetrola.cerco.report.ConsoleReport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * What the engine says at the edges the scenario does not walk: the witness's problems only a person settles (a
 * frozen rule this cerco no longer has, defaults that are not the ones the baseline was kept with) and their
 * acceptance; and the limits of signed exemptions (a version, a budget, a date past and one still ahead).
 */
class EngineLimitsGoldenTest {
  private ScratchProject project;
  private final StringBuilder out = new StringBuilder();

  private void step(String name, Engine engine, Outcome outcome) {
    String report = new ConsoleReport(engine.rules(), engine.autopsies().modelsByRule()).render(outcome)
        .replaceAll(", \\d+ ms\\)", ", <millis> ms)");
    out.append("################ ").append(name).append("\n--- report\n").append(report)
        .append("--- tree\n").append(tree());
  }

  private String tree() {
    return new TreeText(project.file("")).text();
  }

  private void done(String golden) {
    new Golden().assertMatches(golden, project.named(out.toString()));
  }

  @Test
  void whatOnlyAPersonSettlesAboutCercoItself(@TempDir Path temp) throws IOException {
    project = new ScratchProject(temp);
    project.write("src/main/java/p/A.java", project.switching("p", "A", "f"));
    project.write("src/main/java/p/B.java", project.clean("B", "fB"));
    project.engine("1.0").freeze(project.whole());

    Path frozen = project.file(".cerco/sealed/baseline/frozen");
    Files.writeString(frozen, Files.readString(frozen) + "a-rule-gone\n");
    project.write(".cerco/sealed/baseline/a-rule-gone.txt", "# cerco baseline v1 a-rule-gone: count, key\n"
        + "1\tsrc/main/java/p/B.java|p.B.f(int)|gone\n");
    Engine engine = project.engine("1.0");
    step("a frozen rule this cerco no longer has", engine, engine.run(project.whole()));

    Path self = project.file(".cerco/sealed/baseline/self");
    Files.writeString(self, Files.readString(self).replaceAll("(?m)^[0-9a-f]{64}\tdefaults$",
        "0".repeat(64) + "\tdefaults"));
    engine = project.engine("1.0");
    step("defaults that are not the baseline's, and the rule still gone", engine, engine.run(project.whole()));
    engine = project.engine("1.0");
    step("the same over one file", engine, engine.run(project.only("src/main/java/p/B.java")));

    engine = project.engine("1.0");
    out.append("################ problems as approve reads them\n");
    String problems = String.join("\n", engine.witness().problems());
    out.append(problems).append('\n');
    engine.witness().accept();
    out.append("################ accepted\n--- tree\n").append(tree());

    engine = project.engine("1.0");
    step("a full run after the acceptance", engine, engine.run(project.whole()));
    done("engine/witness-problems.txt");
  }

  @Test
  void theLimitsOfSignedExemptions(@TempDir Path temp) throws IOException {
    project = new ScratchProject(temp);
    project.write("src/main/java/p/A.java", project.clean("A", "f"));
    project.engine("1.0").freeze(project.whole());

    project.write("src/main/java/p/V.java", project.switching("p", "V", "fV"));
    project.write("src/main/java/p/W.java", project.switching("p", "W", "fW"));
    project.write("src/main/java/q/X.java", project.switching("q", "X", "fX"));
    project.write("src/main/java/q/Y.java", project.switching("q", "Y", "fY"));
    project.write("src/main/java/p/Z.java", project.casting("Z", "fZ"));
    project.write("src/main/java/p/D.java", project.switching("p", "D", "fD"));
    project.write("src/main/java/p/E.java", project.switching("p", "E", "fE"));
    Path yaml = project.write(".cerco/sealed/exemptions.yaml", """
        exemptions:
          - rule: no-switch
            target: src/main/java/p/V.java
            reason: kept until the next major version, a person said
            category: decision
            untilVersion: 2.0
          - rule: no-switch
            target: src/main/java/p/W.java
            reason: kept until this very version, which has come
            category: decision
            untilVersion: 1.0
          - rule: no-switch
            target: src/main/java/q/**
            reason: a budget of one switch for the q package
            category: decision
            budget: 1
          - rule: no-cast
            target: src/main/java/p/**
            reason: a budget of three casts for the p package
            category: decision
            budget: 3
          - rule: no-switch
            target: src/main/java/p/D.java
            reason: kept until a date that has already passed
            category: decision
            until: 2026-11-01
          - rule: no-switch
            target: src/main/java/p/E.java
            reason: kept until a date eleven days ahead
            category: decision
            until: 2026-11-20
          - rule: no-switch
            target: src/main/java/r/**
            reason: covers a package that has no switch at all
            category: decision
            until: 2027-01-01
        """);
    Engine engine = project.engine("1.0");
    Approval.of(Optional.of(new Digest(Files.readAllBytes(yaml)).hex()), Optional.empty(), "a person",
        LocalDate.of(2026, 11, 9)).write(engine.approvalFile());
    step("exemptions at and past their limits", engine, engine.run(project.whole()));

    engine = project.engine("2.1");
    step("the project past every version", engine, engine.run(project.whole()));

    engine = project.engine("1.0");
    step("one file only: what covers nothing is no problem", engine, engine.run(project.only("src/main/java/p/E.java")));
    done("engine/exemption-limits.txt");
  }
}
