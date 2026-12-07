package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The gate's own sources pass every rule of the gate, held higher than the defaults: ceilings of 300 lines a file and
 * 35 a method (0.35.0 ratchet), and the candidates {@code dispatch-by-key}, {@code family-asked-has-operation},
 * {@code total-visitor} and {@code hollow-abstraction}, which cerco already obeys.
 *
 * <p>The rules adopted from the grammar in 0.37.0 found sites cerco already had. Those are frozen in
 * {@code src/test/resources/selfcheck/frozen.txt}, one line per site, {@code rule key} or, for a ceiling,
 * {@code rule key measure}. The lines are compared as a multiset and work as a ratchet: a site not listed, a second
 * site under a listed key, or a measure that grows fails; a listed site that is gone or measures less fails too, so the
 * list only shrinks. Only the rules in {@link #FREEZABLE} may appear in it. Adding a line is a person's manual edit:
 * {@code -Dselfcheck.freeze=true} only prunes (drops what is solved, lowers what shrank), never adds, and ends red so
 * the rewritten list's diff gets reviewed.
 *
 * <p>A site meant to stay is not frozen but signed in {@link #SIGNED}. A value starting with {@code PENDING SIGNATURE}
 * is a proposal still waiting for a person: the run reports it and does not fail.
 */
class SelfCheckTest {
  private static final Settings RATCHET = new Settings(300, 35, Settings.DEFAULTS.utilitySuffixes(),
      Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), Settings.DEFAULTS.maxExemptions(),
      false, List.of(), true, List.of(), Settings.DEFAULTS.sealedSurface());
  private static final List<String> HELD_CANDIDATES = List.of("dispatch-by-key", "family-asked-has-operation",
      "total-visitor", "hollow-abstraction");
  private static final Path FROZEN = Path.of("src/test/resources/selfcheck/frozen.txt");
  private static final Set<String> CEILINGS = Set.of("method-statements", "method-parameters", "method-decisions",
      "type-fields");
  private static final Set<String> FREEZABLE = Set.of("method-statements", "method-parameters", "method-decisions",
      "type-fields", "optional-asked", "optional-to-null");
  /** Sites that stay, each with who decided it and why. */
  private static final Map<String, String> SIGNED = Map.of(
      "type-fields src/main/java/com/fpetrola/cerco/maven/AbstractCercoMojo.java|com.fpetrola.cerco.maven.AbstractCercoMojo",
      "PENDING SIGNATURE: a Maven mojo receives each parameter as a field; the fields are its configuration surface");

  @Test
  void theGateObeysItsOwnRulesSaveWhatIsFrozenOrSigned() throws IOException {
    List<Finding> findings = findings();
    SIGNED.forEach((key, why) -> {
      if (why.startsWith("PENDING SIGNATURE")) {
        System.out.println("cerco self-check: " + key + " waits for a person to sign: " + why);
      }
    });
    List<String> frozen = Files.readAllLines(FROZEN).stream().filter(line -> !line.isBlank()).toList();
    assertEquals(List.of(), frozen.stream().filter(line -> !FREEZABLE.contains(line.split(" ")[0])).toList(),
        "only " + FREEZABLE + " may be frozen");
    List<String> found = findings.stream().filter(f -> !SIGNED.containsKey(f.rule() + " " + f.key().text()))
        .map(SelfCheckTest::entry).toList();
    if (Boolean.getBoolean("selfcheck.freeze")) {
      Files.write(FROZEN, pruned(frozen, found));
      assertFalse(true, "list rewritten, review the diff of " + FROZEN);
    }
    List<String> unmatched = less(frozen, found);
    assertEquals(List.of(), less(found, frozen).stream()
        .map(line -> findings.stream().filter(f -> entry(f).equals(line)).findFirst()
            .map(f -> f.rule() + " " + f.file() + ":" + f.line() + " " + f.detail()).orElse(line))
        .toList(), "new, repeated or grown");
    assertEquals(List.of(), unmatched, "solved or shrunk: run with -Dselfcheck.freeze=true to prune " + FROZEN);
    List<String> keys = findings.stream().map(f -> f.rule() + " " + f.key().text()).toList();
    assertEquals(List.of(), SIGNED.keySet().stream().filter(key -> !keys.contains(key)).toList());
  }

  /** The lines of one multiset that the other does not cover. */
  private static List<String> less(List<String> these, List<String> those) {
    List<String> left = new ArrayList<>(those);
    return these.stream().filter(line -> !left.remove(line)).toList();
  }

  /** The frozen lines still found, a shrunk measure lowered; never a line that was not there. */
  private static List<String> pruned(List<String> frozen, List<String> found) {
    List<String> left = new ArrayList<>(found);
    List<String> kept = new ArrayList<>();
    for (String line : frozen) {
      if (left.remove(line)) {
        kept.add(line);
        continue;
      }
      Optional<String> lower = left.stream().filter(one -> site(one).equals(site(line)) && measure(one) < measure(line))
          .findFirst();
      lower.ifPresent(one -> {
        left.remove(one);
        kept.add(one);
      });
    }
    return kept;
  }

  private static String site(String line) {
    return CEILINGS.contains(line.split(" ")[0]) ? line.substring(0, line.lastIndexOf(' ')) : line;
  }

  private static int measure(String line) {
    return CEILINGS.contains(line.split(" ")[0]) ? Integer.parseInt(line.substring(line.lastIndexOf(' ') + 1)) : 0;
  }

  private static String entry(Finding finding) {
    String said = finding.rule() + " " + finding.key().text();
    return CEILINGS.contains(finding.rule()) ? said + " " + finding.detail().split(" ")[0] : said;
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
