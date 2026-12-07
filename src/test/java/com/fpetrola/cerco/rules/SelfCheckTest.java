package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The gate's own sources pass every rule of the gate with no baseline, held higher than the defaults: ceilings of 300
 * lines a file and 35 a method (0.35.0 ratchet: green on src/main without freezing anything), and the candidates
 * {@code overridden-to-nothing}, {@code refused-in-the-root}, {@code state-without-behaviour},
 * {@code dispatch-by-key}, which cerco already obeys.
 *
 * <p>The rules adopted from the grammar in 0.37.0 found sites cerco already had. Those are frozen in
 * {@code src/test/resources/selfcheck/frozen.txt} with a ratchet: a finding not listed fails, and a listed finding
 * that is gone fails too, so the list only shrinks. {@code -Dselfcheck.freeze=true} rewrites it from what is found,
 * which a review must see only lose lines. A site meant to stay is not frozen but signed in {@link #SIGNED}.
 */
class SelfCheckTest {
  private static final Settings RATCHET = new Settings(300, 35, Settings.DEFAULTS.utilitySuffixes(),
      Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), Settings.DEFAULTS.maxExemptions(),
      false, List.of(), true, List.of(), Settings.DEFAULTS.sealedSurface());
  private static final List<String> HELD_CANDIDATES = List.of("dispatch-by-key");
  private static final Path FROZEN = Path.of("src/test/resources/selfcheck/frozen.txt");
  /** Sites that stay, each with who decided it and why. */
  private static final Map<String, String> SIGNED = Map.of(
      "type-fields src/main/java/com/fpetrola/cerco/maven/AbstractCercoMojo.java|com.fpetrola.cerco.maven.AbstractCercoMojo",
      "fernando, 0.37.0: a Maven mojo receives each parameter as a field; the fields are its configuration surface");

  @Test
  void theGateObeysItsOwnRulesSaveWhatIsFrozenOrSigned() throws IOException {
    List<Finding> findings = findings();
    if (Boolean.getBoolean("selfcheck.freeze")) {
      Files.write(FROZEN, findings.stream().map(SelfCheckTest::said).filter(key -> !SIGNED.containsKey(key))
          .distinct().toList());
    }
    List<String> frozen = Files.readAllLines(FROZEN).stream().filter(line -> !line.isBlank()).toList();
    assertEquals(List.of(), findings.stream()
        .filter(f -> !frozen.contains(said(f)) && !SIGNED.containsKey(said(f)))
        .map(f -> f.rule() + " " + f.file() + ":" + f.line() + " " + f.detail()).toList());
    List<String> found = findings.stream().map(SelfCheckTest::said).toList();
    assertEquals(List.of(), frozen.stream().filter(line -> !found.contains(line)).toList(),
        "solved: take these lines out of " + FROZEN);
    assertEquals(List.of(), SIGNED.keySet().stream().filter(key -> !found.contains(key)).toList());
  }

  private static String said(Finding finding) {
    return finding.rule() + " " + finding.key().text();
  }

  private List<Finding> findings() {
    Path root = Path.of("").toAbsolutePath();
    List<ParsedFile> parsed = new Parser().parseAll(
        new SourceTree(root, RATCHET.generatedGlobs()).under(List.of(root.resolve("src/main/java"))));
    return Stream.concat(new RuleCatalog(RATCHET).all().stream(),
            new CandidateCatalog().named(HELD_CANDIDATES).stream())
        .flatMap(rule -> new WholeProjectTrial().of(rule, parsed).stream()).sorted().toList();
  }

  @Test
  void theCandidatesItHoldsAreStillCandidates() {
    assertEquals(HELD_CANDIDATES, new CandidateCatalog().named(HELD_CANDIDATES).stream().map(Rule::id).toList());
  }
}
