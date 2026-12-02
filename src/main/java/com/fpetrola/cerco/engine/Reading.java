package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.project.Recall;
import com.fpetrola.cerco.rules.RuleCatalog;

/**
 * The first step of a run: the scope's rules, as adopted, fed its files. A run over a few files starts from what the
 * last whole run learnt about the project, and a whole run leaves what it learnt for those.
 */
final class Reading {
  private final RuleCatalog rules;
  private final Adoption adoption;
  private final Recall recall;
  private final Feed feed = new Feed(new Parser(), new Generated());

  Reading(RuleCatalog rules, Adoption adoption, Recall recall) {
    this.rules = rules;
    this.adoption = adoption;
    this.recall = recall;
  }

  /** The pass of the rules this run judges over the scope's files, with its tests heard. */
  Pass pass(Scope scope, RunLog log) {
    Pass pass = new Pass(adoption.judged(scope.rulesOf(rules), scope, log));
    scope.recalled(pass, recall, log);
    feed.each(scope.files(), pass::visit, pass::generated);
    feed.each(scope.tests(), pass::hear);
    scope.learnt(pass, recall);
    return pass;
  }
}
