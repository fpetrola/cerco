package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.FoundHarvest;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The one way a rule runs: a state of its own fed by every file and every test, and a harvest of it at the end. */
class CollectingRunTest {
  private final Snippets snippets = new Snippets();
  private final ParsedFile a = snippets.parse("src/main/java/p/A.java", "package p; class A {}");
  private final ParsedFile b = snippets.parse("src/main/java/p/B.java", "package p; class B {}");
  private final ParsedFile test = snippets.parse("src/test/java/p/ATest.java", "package p; class ATest {}");

  private Finding at(ParsedFile file) {
    return Key.of(file.name(), "seen").finding("r", 1, "seen");
  }

  @Test
  void aListRunKeepsWhatEachFileYieldsInOrderAndHearsNothing() {
    Inspection run = CollectingRun.of(file -> List.of(at(file)), found -> new FoundHarvest("r", found));
    run.visit(a);
    run.hear(test);
    run.visit(b);
    assertEquals(List.of(at(a), at(b)), run.harvest().findings());
  }

  @Test
  void aStateRunIsToldTheFilesItSeesAndTheTestsItHears() {
    Inspection run = new CollectingRun<List<String>>(new ArrayList<>(), (file, told) -> told.add("saw " + file.name()),
        (use, told) -> told.add("heard " + use.name()), told -> new FoundHarvest("r", told.stream()
            .map(line -> Key.of(line).finding("r", 1, line)).toList()));
    run.visit(a);
    run.hear(test);
    assertEquals(List.of("saw src/main/java/p/A.java", "heard src/test/java/p/ATest.java"),
        run.harvest().findings().stream().map(Finding::detail).toList());
  }
}
