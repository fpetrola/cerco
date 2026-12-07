package com.fpetrola.cerco.golden;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.FullScope;
import com.fpetrola.cerco.engine.PartialScope;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.hooks.MavenOutput;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.report.GateVerdict;
import com.fpetrola.cerco.report.ReportFiles;
import com.fpetrola.cerco.report.Voice;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.io.TempDir;
import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.hooks.Excerpt;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.report.ConsoleReport;
import com.fpetrola.cerco.report.Summary;
import com.fpetrola.cerco.rules.ConceptAsPrimitive;
import com.fpetrola.cerco.rules.FamilyAskedHasOperation;
import com.fpetrola.cerco.rules.HierarchyAskedFromOutside;
import com.fpetrola.cerco.rules.HollowAbstraction;
import com.fpetrola.cerco.rules.ParametersTravelTogether;
import com.fpetrola.cerco.rules.PrimitiveWhereTypeExists;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCard;
import com.fpetrola.cerco.rules.RuleCatalog;
import com.fpetrola.cerco.rules.StateAskedThroughQueries;
import com.fpetrola.cerco.rules.TotalVisitor;
import com.fpetrola.cerco.rules.WholeProjectTrial;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * What the agent reads of each model rule (plan of the second grammar step, D11), compared byte for byte with
 * {@code messages/<id>.txt}. A candidate does not run in the hook: its fixture's findings, taken from a trial of the
 * rule alone, are rendered by the console report with the candidate's card added to the active ones and cut by
 * {@link Excerpt}; that is the report and the cut the hook uses, not the run. An active rule goes the whole way: a
 * full run that keeps the index, an edit, a quick run over the recalled index, the verdict said into a Maven log,
 * and that log read back by {@link MavenOutput} before the cut. A companion test checks that each message says the
 * pattern with its data, the model that is missing, the transformation and what is not a fix.
 */
class ModelMessagesGoldenTest {
  private final Path root = Path.of("/project");
  private final Parser parser = new Parser();

  /** One rule over its fixture. */
  private record Case(Rule rule, Map<String, String> files) {
  }

  private List<Case> cases() {
    return List.of(new Case(new HierarchyAskedFromOutside(), Map.of(
        "src/main/java/p/Ref.java", "package p; interface Ref { void accept(RefVisitor v); }"
            + " class Reg implements Ref {} class Mem implements Ref {} class Ind extends Mem {}",
        "src/main/java/p/Use.java", "package p; class Use {"
            + " int size(Ref r) { return r instanceof Reg ? 1 : 2; }"
            + " Mem memory(Ref r) { return (Mem) r; } }")),
        new Case(new StateAskedThroughQueries(), Map.of(
            "src/main/java/p/Order.java", "package p; class Order { private Status status = Status.NEW;"
                + " boolean isPaid() { return status == Status.PAID; } void pay() { status = Status.PAID; }"
                + " int a() { if (isPaid()) { return 1; } return 0; } int b() { return status == Status.SENT ? 2 : 0; }"
                + " int c() { return isPaid() ? 3 : 0; } } enum Status { NEW, PAID, SENT }")),
        new Case(new FamilyAskedHasOperation(), Map.of(
            "src/main/java/p/Shape.java", "package p; interface Shape {} class Round implements Shape {}"
                + " class Square implements Shape {} class Star implements Shape {}",
            "src/main/java/p/Paint.java", "package p; class Paint {"
                + " int areaOf(Shape s) { return s instanceof Round ? 1 : 2; }"
                + " int areaTwice(Shape s) { if (s instanceof Square) { return 4; } return ((Star) s).hashCode(); } }"
                + " class Draw { int corners(Shape s) { return s instanceof Square ? 4 : 0; } }")),
        new Case(new TotalVisitor(), Map.of(
            "src/main/java/p/Shape.java", "package p; interface Shape { void accept(Look l); }"
                + " class Round implements Shape { public void accept(Look l) { l.visit(this); } }"
                + " class Square implements Shape { public void accept(Look l) { l.visit(this); } }"
                + " class Star implements Shape { public void accept(Look l) { l.visit(this); } }",
            "src/main/java/p/Look.java", "package p; interface Look { void visit(Round r);"
                + " default void visit(Square s) {} default void visit(Star s) {} }")),
        new Case(new ConceptAsPrimitive(), Map.of(
            "src/main/java/p/Gate.java", "package p; class Gate { public void judge(String rule, int limit) {"
                + " System.out.println(rule + limit); } void keep(String rule) { if (rule.isEmpty()) { return; } } }",
            "src/main/java/p/Ledger.java", "package p; class Ledger { Ledger(String rule) { }"
                + " void count(String rule) { } }",
            "src/main/java/p/Report.java", "package p; class Report { void show(String rule) {"
                + " System.out.println(\"[\" + rule + \"]\"); } }",
            "src/main/java/p/Rule.java", "package p; record Rule(String id, int weight) {}")),
        new Case(new PrimitiveWhereTypeExists(), Map.of(
            "src/main/java/p/Point.java", "package p; record Point(int column, int row) {}",
            "src/main/java/p/Paint.java", "package p; class Paint { void dot(String why, int column, int row) { } }")),
        new Case(new HollowAbstraction(), Map.of(
            "src/main/java/p/OrderState.java", "package p; interface OrderState { boolean isPaid(); boolean isOpen(); }"
                + " class Paid implements OrderState { public boolean isPaid() { return true; }"
                + " public boolean isOpen() { return false; } } class Open implements OrderState {"
                + " public boolean isPaid() { return false; } public boolean isOpen() { return true; } }")),
        new Case(new ParametersTravelTogether(), Map.of(
            "src/main/java/p/Board.java", "package p; class Grid {} class Board {"
                + " void put(int row, int column, Grid grid) { } void take(Grid where, int column, int row) { } }",
            "src/main/java/p/Paint.java", "package p; class Paint { void dot(int column, Grid g, int row) { } }",
            "src/main/java/p/Cell.java", "package p; record Cell(Grid grid, int row, int column) {}")));
  }

  private String message(Case one) {
    List<ParsedFile> files = one.files().entrySet().stream().sorted(Map.Entry.comparingByKey())
        .map(file -> parser.parse(new SourceFile(root, root.resolve(file.getKey())), file.getValue())).toList();
    List<Finding> found = new WholeProjectTrial().of(one.rule(), files).stream().sorted().toList();
    Outcome outcome = new Outcome("quick", files.size(), found, List.of(), 0, 0, List.of(), List.of(), List.of(), 0,
        List.of(), List.of());
    Map<String, RuleCard> cards = new HashMap<>(new RuleCatalog(Settings.DEFAULTS).cards());
    cards.put(one.rule().id(), one.rule().card());
    String report = new ConsoleReport(cards, Map.of()).render(outcome);
    return new Excerpt(report, new Summary(outcome, "target/cerco/quick.txt").line(), Excerpt.LIMIT).text();
  }

  @Test
  void eachModelRuleSaysWhatTheAgentReads() {
    cases().forEach(one -> new Golden().assertMatches("messages/" + one.rule().id() + ".txt", message(one)));
  }

  @Test
  void eachMessageSaysThePatternTheModelTheTransformationAndWhatIsNotAFix() {
    cases().forEach(one -> {
      String text = message(one);
      assertTrue(text.contains("[" + one.rule().id() + "]"), text);
      assertTrue(text.contains("  src/main/java/"), "the pattern and where: " + text);
      assertTrue(text.contains("      missing: "), "the model that is missing: " + text);
      assertTrue(text.contains("      do: "), "the transformation: " + text);
      assertTrue(text.contains("  not a fix: "), "what is not a fix: " + text);
    });
  }

  /** An active rule over a project on disk, through the engine and the verdict as the hook reads them. */
  private String hooked(Path root, String before, String after) throws IOException {
    Path file = root.resolve("src/main/java/p/Order.java");
    Files.createDirectories(file.getParent());
    Files.writeString(file, before);
    Clock clock = Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC);
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    Scope whole = new FullScope("reactor", new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(root.resolve("src/main/java"))));
    workspace.engine().freeze(whole);
    assertTrue(workspace.engine().run(whole).green());
    Files.writeString(file, after);
    Outcome quick = workspace.engine().run(new PartialScope("quick", List.of(new SourceFile(root, file))));
    StringBuilder log = new StringBuilder();
    Voice maven = new Voice() {
      public void info(String text) {
        log.append("[INFO] ").append(text).append('\n');
      }

      public void warn(String text) {
        log.append("[WARNING] ").append(text).append('\n');
      }

      public void error(String text) {
        log.append("[ERROR] ").append(text).append('\n');
      }
    };
    String refusal = new GateVerdict(new ConsoleReport(workspace.rules(), workspace.modelsByRule()), true,
        new ReportFiles(new Layout(root))).told(quick, maven).orElseThrow();
    log.append("[ERROR] Failed to execute goal com.github.fpetrola:cerco:1.0:quick (default-cli) on project p: ")
        .append(refusal).append(" -> [Help 1]\n[ERROR] \n[ERROR] To see the full stack trace of the errors\n");
    MavenOutput output = new MavenOutput(log.toString());
    return new Excerpt(output.forAgent(), output.verdict(), Excerpt.LIMIT).text().replaceAll("\\d+ ms\\)", "0 ms)");
  }

  @Test
  void anActiveRuleSaysWhatTheAgentReadsThroughTheEngineAndMaven(@TempDir Path root) throws IOException {
    String text = hooked(root, ORDER.formatted(""), ORDER.formatted(
        " int c() { return status == Status.NEW ? 3 : 0; }"));
    new Golden().assertMatches("messages/state-asked-across-methods.txt", text);
    assertTrue(text.contains("[state-asked-across-methods] 1 new") && text.contains("  not a fix: ")
        && text.contains("      missing: ") && text.contains("      do: "), text);
  }

  private static final String ORDER = "package p; class Order { private Status status = Status.NEW;"
      + " void pay() { status = Status.PAID; }"
      + " int a() { if (status == Status.PAID) { return 1; } return 0; }"
      + " int b() { return status == Status.SENT ? 2 : 0; }%s }"
      + " enum Status { NEW, PAID, SENT }";
}
