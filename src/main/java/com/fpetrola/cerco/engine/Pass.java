package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.model.Harvest;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.project.Recall;
import com.fpetrola.cerco.rules.Inspection;
import com.fpetrola.cerco.rules.Rule;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One pass over the project: a run of every rule, each fed the same file in turn right after the project learnt it,
 * and the digest of each file's code.
 */
final class Pass {
  private final Map<String, Inspection> byRule = new LinkedHashMap<>();
  private final Digests digests = new Digests();
  private final Project project = new Project();

  Pass(List<Rule> rules) {
    rules.forEach(rule -> byRule.put(rule.id(), rule.inspection(project)));
  }

  void visit(ParsedFile file) {
    project.learn(file);
    byRule.values().forEach(inspection -> inspection.visit(file));
    digests.keep(file);
  }

  /** A file a tool wrote: no rule judges it, and the digests say it is generated. */
  void generated(ParsedFile file) {
    digests.keepGenerated(file);
  }

  /** A test of the project: heard by every run for who uses what, and part of what the project's digest covers. */
  void hear(ParsedFile test) {
    byRule.values().forEach(inspection -> inspection.hear(test));
    digests.keep(test);
  }

  /** Every file of the project went through: the rules may take what the project does not declare as foreign. */
  void sawEveryFile() {
    project.markWhole();
  }

  /** What the project declares is kept for the runs over a few files. */
  void leaveFor(Recall recall) {
    recall.keep(project);
  }

  /** A run over a few files starts from what the last whole run learnt; answers with what went wrong, if it did. */
  Optional<String> remember(Recall recall) {
    return recall.remind(project);
  }

  Digests digests() {
    return digests;
  }

  /** What the rule's run produced: asked once per rule, after every file went through. */
  Harvest harvest(Rule rule) {
    return byRule.get(rule.id()).harvest();
  }
}
