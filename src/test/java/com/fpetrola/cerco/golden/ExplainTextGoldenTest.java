package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.report.ExplainText;
import com.fpetrola.cerco.rules.RuleCatalog;
import org.junit.jupiter.api.Test;

/**
 * What `mvn cerco:explain` prints, byte for byte, over a fixed baseline: its freeze date and what it froze of each rule,
 * the ceilings of the budget rules counted by key (a counted file of theirs, left over, does not count).
 */
class ExplainTextGoldenTest {

  @Test
  void theCatalogueExplainedOverAFixedBaseline() {
    BaselineStore store = new BaselineStore(GoldenCorpus.HOME.resolve("explain-baseline"));
    new Golden().assertMatches("explain.txt", new ExplainText().render(new RuleCatalog(Settings.DEFAULTS), store));
  }
}
