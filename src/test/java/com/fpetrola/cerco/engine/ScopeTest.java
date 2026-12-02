package com.fpetrola.cerco.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.exemptions.Unused;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A run over the whole project and one over a part differ in what they run, keep, adopt and call stale. */
class ScopeTest {
  private static final String A = "src/main/java/p/A.java";
  private static final String GONE_KEY = "src/main/java/p/Gone.java|p.Gone|switch";
  private final Path root = Path.of("/project");
  private final List<SourceFile> files = List.of(new SourceFile(root, root.resolve(A)));
  private final Scope whole = new FullScope("reactor", files);
  private final Scope part = new PartialScope("quick", files);
  private final RuleCatalog rules = new RuleCatalog(Settings.DEFAULTS);

  private List<String> ids(List<Rule> some) {
    return some.stream().map(Rule::id).toList();
  }

  @Test
  void theWholeProjectRunsEveryRuleAndAPartOnlyThePerFileOnes() {
    assertEquals(ids(rules.all()), ids(whole.rulesOf(rules)));
    assertEquals(ids(rules.perFile()), ids(part.rulesOf(rules)));
    assertEquals(Set.of(A), part.names());
  }

  @Test
  void aWholeRunAdoptsTheRulesThatArrivedAndAPartSkipsThem() {
    List<Rule> active = rules.perFile();
    List<Rule> arrived = active.subList(0, 1);
    List<String> wholeNotes = new ArrayList<>();
    assertEquals(active, whole.adopted(active, arrived, wholeNotes));
    assertTrue(wholeNotes.get(0).contains("is new to this project"), wholeNotes.toString());
    List<String> partNotes = new ArrayList<>();
    assertEquals(active.subList(1, active.size()), part.adopted(active, arrived, partNotes));
    assertTrue(partNotes.get(0).contains("skipped until a full run"), partNotes.toString());
  }

  @Test
  void onlyAWholeRunCallsAnUnusedExemptionStaleAndReleasesFrozenEntries() {
    assertEquals(Unused.STALE, whole.unused());
    assertEquals(Unused.UNSEEN, part.unused());
    Retention wholeRetention = whole.retention((rule, file) -> true, root);
    assertFalse(wholeRetention.entry("no-switch", A + "|p.A|switch"));
    assertTrue(wholeRetention.gone(GONE_KEY));
    Retention partRetention = part.retention((rule, file) -> true, root);
    assertTrue(partRetention.entry("no-switch", A + "|p.A|switch"));
    assertFalse(partRetention.gone(GONE_KEY));
  }
}
