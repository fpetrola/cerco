package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.FoundHarvest;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Project;
import java.util.List;

/** A file the parser could not read: nothing else can be checked in it, so that is a finding of its own. */
public final class Unparseable extends CardedRule {

  private static final RuleCard CARD = new RuleCard("parseable",
      "the gate sees every file",
      "a source file the parser rejects cannot be checked, so it fails until it parses",
      "fix the syntax, or if the file uses a newer Java than the parser knows, report it as a gate limitation");

  public Unparseable() {
    super(CARD);
  }

  @Override
  public Inspection inspection(Project project) {
    return CollectingRun.of(file -> file.problem()
            .map(problem -> List.of(Key.of(file.name(), "parse").finding(id(), 1, problem))).orElse(List.of()),
        found -> new FoundHarvest(id(), found));
  }
}
