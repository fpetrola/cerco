package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.FrozenCount;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.surface.Reach;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The active catalogue answers about its rules, so nobody outside it walks them; the candidates are apart. */
class RuleCatalogTest {
  private final RuleCatalog catalog = new RuleCatalog(Settings.DEFAULTS);

  @Test
  void aFreezeRunsEveryRuleButTheOnesWhoseWayOutIsASignature(@TempDir Path root) {
    Settings sealed = new Settings(400, 40, Settings.DEFAULTS.utilitySuffixes(), Settings.DEFAULTS.factoryPrefixes(),
        List.of(), 10, false, List.of(), true, List.of(), Optional.of(Reach.PROMISES.word()));
    RuleCatalog project = new RuleCatalog(sealed, new Layout(root));
    assertTrue(project.ids().contains(SealedSurface.ID));
    assertFalse(project.baselined().stream().map(Rule::id).toList().contains(SealedSurface.ID));
    assertEquals(project.all().size() - 1, project.baselined().size());
  }

  @Test
  void itHandsOutWhatEachActiveRuleSaysByItsId() {
    assertEquals(catalog.ids(), catalog.cards().keySet());
    assertEquals("file-length", catalog.cards().get("file-length").id());
  }

  @Test
  void explainedItListsEveryActiveRuleInReportOrderWithWhatTheBaselineFroze() {
    FrozenCount none = new FrozenCount() {
      @Override
      public int counted(String rule) {
        return 0;
      }

      @Override
      public int ceilinged(String rule) {
        return 0;
      }
    };
    String explained = catalog.explained(none);
    assertTrue(explained.startsWith("\nparseable  (frozen: 0)\n"));
    assertTrue(explained.indexOf("\nfile-length  (frozen: 0)") < explained.indexOf("\nflag-argument  (frozen: 0)"));
  }

  @Test
  void theCandidatesAreKnownButDoNotGate() {
    List<String> candidates = new CandidateCatalog().all().stream().map(Rule::id).toList();
    assertTrue(candidates.contains("unused-member"));
    assertTrue(catalog.known().containsAll(candidates));
    assertFalse(catalog.ids().contains("unused-member"));
    assertEquals(candidates, catalog.toSurvey(List.of()).stream().map(Rule::id).toList());
  }
}
