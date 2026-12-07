package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The gate's own sources pass every rule of the gate with no baseline, held higher than the defaults: ceilings of 300
 * lines a file and 35 a method (0.35.0 ratchet: green on src/main without freezing anything), and the candidates
 * {@code overridden-to-nothing}, {@code refused-in-the-root}, {@code state-without-behaviour},
 * {@code dispatch-by-key} and {@code type-methods}, which cerco already obeys.
 */
class SelfCheckTest {
  private static final Settings RATCHET = new Settings(300, 35, Settings.DEFAULTS.utilitySuffixes(),
      Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), Settings.DEFAULTS.maxExemptions(),
      false, List.of(), true, List.of(), Settings.DEFAULTS.sealedSurface());
  private static final List<String> HELD_CANDIDATES = List.of("overridden-to-nothing", "refused-in-the-root",
      "state-without-behaviour", "dispatch-by-key", "type-methods");

  @Test
  void theGateObeysItsOwnRules() {
    Path root = Path.of("").toAbsolutePath();
    List<ParsedFile> parsed = new Parser().parseAll(
        new SourceTree(root, RATCHET.generatedGlobs()).under(List.of(root.resolve("src/main/java"))));
    List<Finding> findings = Stream.concat(new RuleCatalog(RATCHET).all().stream(),
            new CandidateCatalog().named(HELD_CANDIDATES).stream())
        .flatMap(rule -> new WholeProjectTrial().of(rule, parsed).stream()).sorted().toList();
    assertEquals(List.of(), findings.stream().map(f -> f.rule() + " " + f.file() + ":" + f.line() + " " + f.detail())
        .toList());
  }

  @Test
  void theCandidatesItHoldsAreStillCandidates() {
    assertEquals(HELD_CANDIDATES, new CandidateCatalog().named(HELD_CANDIDATES).stream().map(Rule::id).toList());
  }
}
