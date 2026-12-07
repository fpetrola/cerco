package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.CandidateCatalog;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.WholeProjectTrial;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * How many findings each candidate has over cerco's own live sources: the size of making cerco obey it. It asserts
 * nothing and is left out of the default build: {@code mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups=}.
 */
@Tag("metrics")
class GrammarSelfMetricTest {

  @Test
  void everyCandidateOverCerco() {
    Path root = Path.of("").toAbsolutePath();
    List<ParsedFile> main = new Parser().parseAll(new SourceTree(root, Settings.DEFAULTS.generatedGlobs())
        .under(List.of(root.resolve("src/main/java"))));
    StringBuilder out = new StringBuilder("candidates over cerco's live sources:\n");
    for (Rule rule : new CandidateCatalog().all()) {
      out.append(String.format("%6d  %s%n", new WholeProjectTrial().of(rule, main).size(), rule.id()));
    }
    System.out.print(out);
  }
}
