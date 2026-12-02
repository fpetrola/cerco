package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.surface.Reach;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * What every rule finds over the frozen corpus, byte for byte: one line per finding, by rule in the order of the
 * report, then by unit of the corpus, then by finding. With the defaults, and strict (ceilings 200/20, tests judged, the public surface sealed).
 */
class RuleFindingsGoldenTest {
  static final String HEADER = "# rule\tunit\tfile\tline\tkey\tdetail\treading\n";
  static final Settings STRICT = new Settings(200, 20, Settings.DEFAULTS.utilitySuffixes(),
      Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), 10, true, List.of(), true, List.of(),
      Optional.of("public"));
  private static final List<CorpusUnit> UNITS = new GoldenCorpus().units();

  @Test
  void withTheDefaults(@TempDir Path seals) {
    new Golden().assertMatches("findings-default.txt",
        render(new GoldenRun(Settings.DEFAULTS, Reach.PROMISES), seals));
  }

  @Test
  void strict(@TempDir Path seals) {
    new Golden().assertMatches("findings-strict.txt", render(new GoldenRun(STRICT, Reach.PUBLIC), seals));
  }

  static String render(GoldenRun run, Path seals) {
    List<List<String>> byRule = new ArrayList<>();
    for (int at = 0; at < UNITS.size(); at++) {
      CorpusUnit unit = UNITS.get(at);
      List<Rule> rules = run.rules(freshSeal(seals.resolve(String.valueOf(at))));
      for (int index = 0; index < rules.size(); index++) {
        if (byRule.size() <= index) {
          byRule.add(new ArrayList<>());
        }
        Rule rule = rules.get(index);
        List<String> lines = byRule.get(index);
        lines.addAll(lines(run, rule, unit));
      }
    }
    StringBuilder out = new StringBuilder(HEADER);
    byRule.forEach(lines -> lines.forEach(line -> out.append(line).append('\n')));
    return out.toString();
  }

  /**
   * The findings of the rule over the unit; a rule that throws on some code of the corpus (a snippet that does not
   * compile, say) is pinned as that throw, one line with `!` for a file: the golden fixes behaviour, it does not fix it.
   */
  private static List<String> lines(GoldenRun run, Rule rule, CorpusUnit unit) {
    try {
      return run.findings(rule, unit).stream().sorted().map(finding -> line(rule, unit, finding)).toList();
    } catch (RuntimeException thrown) {
      return List.of(String.join("\t", rule.id(), unit.name(), "!", "0", "-",
          flat(thrown.getClass().getSimpleName() + ": " + thrown.getMessage()), "-"));
    }
  }

  private static String line(Rule rule, CorpusUnit unit, Finding finding) {
    return String.join("\t", rule.id(), unit.name(), finding.file(), String.valueOf(finding.line()),
        flat(finding.key().text()), flat(finding.detail()), flat(finding.reading().map(Reading::line).orElse("-")));
  }

  private static String flat(String text) {
    return text.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r");
  }

  private static Path freshSeal(Path dir) {
    try {
      Files.createDirectories(dir);
      try (Stream<Path> files = Files.list(new GoldenCorpus().seal())) {
        for (Path file : files.toList()) {
          Files.copy(file, dir.resolve(file.getFileName()));
        }
      }
      return dir;
    } catch (IOException e) {
      throw new UncheckedIOException("could not copy the fixed seal", e);
    }
  }
}
