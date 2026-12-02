package com.fpetrola.cerco.golden;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.surface.Reach;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The goldens pin every rule at work: each id has at least one finding over the corpus, with one setting or other. */
class GoldenCoverageTest {

  @Test
  void everyRuleFindsSomethingInTheCorpus(@TempDir Path seal) {
    Golden golden = new Golden();
    Set<String> found = Stream.of("findings-default.txt", "findings-strict.txt")
        .flatMap(name -> golden.text(name).lines()).filter(line -> !line.startsWith("#"))
        .map(line -> line.split("\t", -1)).filter(fields -> !fields[2].equals("!")).map(fields -> fields[0])
        .collect(Collectors.toSet());
    List<String> silent = new GoldenRun(Settings.DEFAULTS, Reach.PROMISES).rules(seal).stream().map(Rule::id)
        .filter(id -> !found.contains(id)).toList();
    assertEquals(List.of(), silent);
  }
}
