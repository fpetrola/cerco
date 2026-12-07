package com.fpetrola.cerco.golden;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fpetrola.cerco.autopsy.Owed;
import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.engine.Survey;
import com.fpetrola.cerco.engine.Survey.Surveyed;
import com.fpetrola.cerco.engine.Waiting;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.report.ConsoleReport;
import com.fpetrola.cerco.report.JsonReport;
import com.fpetrola.cerco.report.Summary;
import com.fpetrola.cerco.report.SurveyReport;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * What cerco shows: the console report byte for byte over outcomes that take each of its branches, the survey report
 * over a small reactor, and the JSON report as a JSON tree (its `owed` entries are Map.of, whose key order is not
 * fixed; it is not a signed format, so the tree is what is pinned).
 */
class ReportGoldenTest {
  private static final String JSON = "reports/json.json";
  private final RuleCatalog rules = new RuleCatalog(Settings.DEFAULTS);
  private final Map<String, Map<String, Long>> models = Map.of("no-switch",
      new LinkedHashMap<>(Map.of("variation-as-data", 3L)));

  private Reading reading(MissingModel model) {
    return new Reading(model, "the value is compared against constants", "give each value a type that does it");
  }

  private List<Finding> fresh() {
    List<Finding> found = new ArrayList<>();
    IntStream.rangeClosed(1, 27).forEach(line -> found.add(new Finding("no-switch", "src/main/java/p/A.java", line,
        Key.parse("src/main/java/p/A.java|p.A.f" + line + "(int)|switch(x)"), "switch on x in p.A.f" + line
            + "(int)")));
    found.set(0, found.get(0).read(reading(MissingModel.VARIATION_AS_DATA)));
    found.add(new Finding("plural-name", "src/main/java/p/Things.java", 3,
        Key.parse("src/main/java/p/Things.java|p.Things"),
        "Things is named in plural").read(reading(MissingModel.CONCEPT_WITHOUT_A_CLASS)));
    found.add(new Finding("parseable", "src/main/java/p/Broken.java", 1, Key.parse("src/main/java/p/Broken.java"),
        "does not parse: ';' expected"));
    found.add(new Finding("not-a-rule", "src/main/java/p/B.java", 9, Key.parse("src/main/java/p/B.java|x"),
        "a rule cerco "
        + "does not know"));
    return found.stream().sorted().toList();
  }

  private List<Owed> owed() {
    return List.of(new Owed("2026-11-09-no-switch", "no-switch", ".cerco/autopsies/pending/2026-11-09-no-switch.md",
        List.of("Cause: what was missing", "Principle: the design principle at stake")),
        new Owed("2026-11-09-a-rule", "a-rule", ".cerco/autopsies/2026-11-09-x.md", List.of()));
  }

  private Map<String, Outcome> outcomes() {
    Finding exempted = new Finding("no-cast", "src/main/java/p/C.java", 4,
        Key.parse("src/main/java/p/C.java|p.C.f|(String) o"),
        "cast to String");
    Map<String, Outcome> outcomes = new LinkedHashMap<>();
    outcomes.put("green", new Outcome("reactor", 12, List.of(), List.of(), 0, 3, List.of(), List.of(), List.of(), 42,
        List.of(), List.of()));
    outcomes.put("green with notes and exempted", new Outcome("quick", 1, List.of(), List.of(exempted), 2, 0,
        List.of(), List.of("an exemption expires in 3 days", "a second note"), List.of(), 7, List.of(), List.of()));
    outcomes.put("red, everything", new Outcome("reactor", 40, fresh(), List.of(exempted), 1, 5, owed(),
        List.of("a note"), List.of("a problem", "another problem"), 1234, List.of(), List.of()));
    outcomes.put("only problems", new Outcome("module m2", 3, List.of(), List.of(), 0, 0, List.of(), List.of(),
        List.of("exemptions.yaml is not approved"), 5, List.of(exempted),
        List.of(new Waiting("unsigned exemptions or configuration", "exemptions.yaml is not approved"))));
    outcomes.put("owed and problems", new Outcome("reactor", 3, List.of(), List.of(), 1, 0, owed().subList(0, 1),
        List.of(), List.of("a problem"), 5, List.of(), List.of()));
    return outcomes;
  }

  @Test
  void theConsoleReportOfEachKindOfOutcome() {
    StringBuilder out = new StringBuilder();
    outcomes().forEach((name, outcome) -> out.append("##### ").append(name).append('\n')
        .append(new ConsoleReport(rules, models).render(outcome)));
    new Golden().assertMatches("reports/console.txt", out.toString());
  }

  /** A red with more rules than the line names, so it says how many it leaves out. */
  private Outcome sixRules() {
    List<Finding> found = new ArrayList<>(List.of("no-cast", "no-switch", "plural-name", "method-length",
        "file-length", "unused-member").stream().map(rule -> new Finding(rule, "src/main/java/p/" + rule + ".java", 1,
            Key.parse("src/main/java/p/" + rule + ".java|" + rule), "a " + rule)).toList());
    return new Outcome("quick", 6, found.stream().sorted().toList(), List.of(), 0, 0, List.of(), List.of(), List.of(),
        9, List.of(), List.of());
  }

  /** The red a person met in a project: one new finding, and a complete surface proposal only they can sign. */
  private Outcome proposalWaits() {
    Finding entrance = new Finding("unpromised-member", "guia-kernel/src/main/java/com/fpetrola/guia/Guia.java", 10,
        Key.parse("guia-kernel/src/main/java/com/fpetrola/guia/Guia.java|com.fpetrola.guia.Guia()"),
        "Guia.Guia() is an entrance to the module the seal does not have: propose it, or keep it out of reach");
    String problem = ".cerco/surface/pending/proposal.md is complete: a person reads it and signs with "
        + "`mvn cerco:approve`, or says no and the new members are taken back. Not yours; tell them and stop.";
    return new Outcome("reactor", 9, List.of(entrance), List.of(), 0, 0, List.of(), List.of(), List.of(problem), 9,
        List.of(), List.of(new Waiting("surface proposal", problem)));
  }

  @Test
  void theSummaryLineOfEachKindOfOutcome() {
    Map<String, Outcome> all = outcomes();
    all.put("six rules", sixRules());
    all.put("a proposal waits", proposalWaits());
    StringBuilder out = new StringBuilder();
    all.forEach((name, outcome) -> out.append(name).append('\t')
        .append(new Summary(outcome, "target/cerco/" + outcome.label() + ".txt").line()).append('\n'));
    new Golden().assertMatches("reports/summary.txt", out.toString());
  }

  @Test
  void theJsonReportAsATree(@TempDir Path dir) throws IOException {
    ObjectMapper mapper = new ObjectMapper();
    ObjectNode all = mapper.createObjectNode();
    for (Map.Entry<String, Outcome> one : outcomes().entrySet()) {
      Path file = dir.resolve("nested").resolve(one.getKey() + ".json");
      new JsonReport().write(one.getValue(), file);
      ObjectNode tree = (ObjectNode) mapper.readTree(file.toFile());
      tree.put("millis", 0);
      all.set(one.getKey(), tree);
    }
    Golden golden = new Golden();
    if (Boolean.getBoolean("golden.update")) {
      golden.assertMatches(JSON, mapper.writerWithDefaultPrettyPrinter().writeValueAsString(all) + "\n");
    }
    JsonNode expected = mapper.readTree(golden.text(JSON));
    assertEquals(expected, all);
  }

  private void write(Path root, String name, String code) throws IOException {
    Path file = root.resolve(name);
    Files.createDirectories(file.getParent());
    Files.writeString(file, code);
  }

  private List<SourceFile> under(Path root, String... sourceRoots) {
    return new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(sourceRoots).stream().map(root::resolve).toList());
  }

  @Test
  void theSurveyReportOverASmallReactor(@TempDir Path root) throws IOException {
    write(root, "src/main/java/p/A.java", "package p; public class A { public int f(int x) { switch (x) { default: "
        + "return 1; } } int g(int y) { switch (y) { default: return 2; } } public String name() { return \"a\"; } }");
    write(root, "src/main/java/p/Things.java", "package p; public interface Things { void each(Runnable r); }");
    String longModule = "modules/a-module-with-a-name-longer-than-forty-characters";
    write(root, longModule + "/src/main/java/q/B.java", "package q; public class B { public Object f(Object o) "
        + "{ return (String) o; } public boolean on() { return true; } }");
    write(root, "src/test/java/p/ATest.java", "package p; class ATest { void t() { new A().f(1); } }");
    Map<String, List<SourceFile>> modules = new LinkedHashMap<>();
    modules.put("", under(root, "src/main/java"));
    modules.put(longModule, under(root, longModule + "/src/main/java"));
    modules.put("empty", List.of());
    List<Rule> chosen = rules.toSurvey(List.of("no-switch", "no-cast", "plural-name", "unused-member"));
    Locale before = Locale.getDefault();
    Locale.setDefault(Locale.US);
    try {
      List<Surveyed> surveyed = new Survey(chosen).take(modules, under(root, "src/test/java"));
      new Golden().assertMatches("reports/survey.txt", 
          new SurveyReport(chosen.stream().map(Rule::id).toList(), 1).render(surveyed));
    } finally {
      Locale.setDefault(before);
    }
  }

  /** The mirror over a toy reactor whose measures take every percentile, a family, a chain of extends and data. */
  @Test
  void theMirrorOverAToyReactor(@TempDir Path root) throws IOException {
    write(root, "shapes/src/main/java/p/Shape.java", "package p; public abstract class Shape { int size;"
        + " abstract int area(); int twice() { return area() * 2; } public boolean equals(Object o) {"
        + " return o instanceof Shape; } }");
    write(root, "shapes/src/main/java/p/Kinds.java", "package p; class Square extends Shape { int area() {"
        + " return size * size; } } class Circle extends Shape { int area() { return 3 * size; } }"
        + " class Dot extends Shape { int area() { if (size > 0) { return 1; } return 0; } }"
        + " class Big extends Square { Big(int a, int b) { } int area() { for (int i = 0; i < size; i++) {"
        + " if (i > 2 && size > 1) { return i; } } return size; } }");
    write(root, "data/src/main/java/q/Bean.java", "package q; import java.util.*; class Bean { int a; List<String> xs;"
        + " int getA() { return a; } void setA(int a) { this.a = a; } int count() { return xs.size(); }"
        + " void each() { xs.forEach(System.out::println); } int f(Object o) { return ((Number) o).intValue(); }"
        + " static String ofText(String s) { return s; } }");
    Map<String, List<SourceFile>> modules = new LinkedHashMap<>();
    modules.put("shapes", under(root, "shapes/src/main/java"));
    modules.put("data", under(root, "data/src/main/java"));
    List<Surveyed> surveyed = new Survey(List.of()).take(modules, List.of());
    new Golden().assertMatches("reports/survey-mirror.txt", new SurveyReport(List.of(), 1).render(surveyed));
  }
}
