package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.FoundHarvest;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Project;
import java.util.List;

/** A file the parser could not read: nothing else can be checked in it, so that is a finding of its own. */
public final class Unparseable implements Rule {

  @Override
  public String id() {
    return "parseable";
  }

  @Override
  public String principle() {
    return "the gate sees every file";
  }

  @Override
  public String description() {
    return "a source file the parser rejects cannot be checked, so it fails until it parses";
  }

  @Override
  public String remedy() {
    return "fix the syntax, or if the file uses a newer Java than the parser knows, report it as a gate limitation";
  }

  @Override
  public Inspection inspection(Project project) {
    return CollectingRun.of(file -> file.problem()
            .map(problem -> List.of(Key.of(file.name(), "parse").finding(id(), 1, problem))).orElse(List.of()),
        found -> new FoundHarvest(id(), found));
  }
}
