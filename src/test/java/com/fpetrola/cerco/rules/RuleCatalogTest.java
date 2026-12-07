package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.surface.Reach;
import com.fpetrola.cerco.surface.Seal;
import com.fpetrola.cerco.surface.SealUpkeep;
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
    BaselineStore store = new BaselineStore(root.resolve("baseline"));
    Seal seal = new Seal(root.resolve("surface"));
    RuleCatalog project = new RuleCatalog(sealed, store, seal, new SealUpkeep(seal));
    assertTrue(project.ids().contains(SealedSurface.ID));
    assertFalse(project.baselined(store).stream().map(Rule::id).toList().contains(SealedSurface.ID));
    assertEquals(project.all().size() - 1, project.baselined(store).size());
  }

  @Test
  void itHandsOutWhatEachActiveRuleSaysByItsId() {
    assertEquals(catalog.ids(), catalog.cards().keySet());
    assertEquals("file-length", catalog.cards().get("file-length").id());
  }

  @Test
  void explainedItListsEveryActiveRuleInReportOrderWithWhatTheBaselineFroze(@TempDir Path root) {
    String explained = catalog.explained(new BaselineStore(root));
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

  /**
   * 0.39.0: the two dispatch rules of the second step of the grammar gate, and family-asked-has-operation takes the
   * place of hierarchy-asked-from-outside, which is retired: an autopsy that asked for the old one is answered.
   */
  @Test
  void theDispatchRulesOfTheModelGateAndTheFamilyReplacesTheHierarchyAskedFromOutside() {
    List<String> candidates = new CandidateCatalog().all().stream().map(Rule::id).toList();
    assertTrue(catalog.ids().containsAll(List.of("family-asked-has-operation", "total-visitor")));
    assertFalse(candidates.contains("family-asked-has-operation"));
    assertFalse(candidates.contains("total-visitor"));
    assertFalse(candidates.contains("hierarchy-asked-from-outside"));
    assertFalse(catalog.ids().contains("hierarchy-asked-from-outside"));
    assertTrue(catalog.known().contains("hierarchy-asked-from-outside"));
  }
}
