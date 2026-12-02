package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.Rules;
import com.fpetrola.cerco.surface.Reach;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The metric each phase of the refactor writes down: how many findings strict cerco (tests judged, ceilings 200/20,
 * the surface sealed at promises, adopted as it stands) has over its own live sources, by rule. It asserts nothing and
 * is left out of the default build: {@code mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups=}.
 */
@Tag("metrics")
class StrictSelfMetricTest {
  private static final Settings STRICT = new Settings(200, 20, Settings.DEFAULTS.utilitySuffixes(),
      Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), 10, true, List.of(), true, List.of(),
      Optional.of(Reach.PROMISES.word()));

  @Test
  void strictCercoOverItself(@TempDir Path elsewhere) {
    Path root = Path.of("").toAbsolutePath();
    SourceTree sources = new SourceTree(root, STRICT.generatedGlobs());
    Parser parser = new Parser();
    List<ParsedFile> main = parser.parseAll(sources.under(List.of(root.resolve("src/main/java"))));
    List<ParsedFile> tests = parser.parseAll(sources.under(List.of(root.resolve("src/test/java"))));
    CorpusUnit live = new CorpusUnit("live", main, tests);
    GoldenRun run = new GoldenRun(STRICT, Reach.PROMISES);
    StringBuilder out = new StringBuilder("strict cerco over its live sources:\n");
    int total = 0;
    for (Rule rule : new Rules(STRICT, new Layout(elsewhere)).all()) {
      int found = run.findings(rule, live).size();
      total += found;
      if (found > 0) {
        out.append(String.format("%6d  %s%n", found, rule.id()));
      }
    }
    out.append(String.format("%6d  total%n", total));
    System.out.print(out);
  }
}
