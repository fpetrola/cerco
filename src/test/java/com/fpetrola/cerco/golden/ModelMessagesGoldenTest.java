package com.fpetrola.cerco.golden;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.hooks.Excerpt;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.report.ConsoleReport;
import com.fpetrola.cerco.report.Summary;
import com.fpetrola.cerco.rules.HierarchyAskedFromOutside;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCard;
import com.fpetrola.cerco.rules.RuleCatalog;
import com.fpetrola.cerco.rules.WholeProjectTrial;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * What the agent reads of each model rule (plan of the second grammar step, D11): a minimal fixture per rule, its
 * findings rendered by the report the hook hands over whole ({@link ConsoleReport}, then {@link Excerpt}), compared
 * byte for byte with {@code messages/<id>.txt}. A candidate does not run in the hook, so its card is added to the
 * active ones for the report, as the self-check adds its held candidates. A companion test checks that each message
 * says the pattern with its data, the model that is missing, the transformation and what is not a fix.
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
            + " Mem memory(Ref r) { return (Mem) r; } }")));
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
}
