package com.fpetrola.cerco.autopsy;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.model.Key;
import java.util.Set;

/**
 * What a candidate rule is checked against: the rules the running cerco gates with, the baseline that says what each
 * one had marked, the filed autopsies, and the places in the project.
 */
public final class Evidence {
  private final ReferenceIndex references;
  private final Catalog catalog;
  private final Set<String> rules;
  private final BaselineStore frozen;

  public Evidence(ReferenceIndex references, Catalog catalog, Set<String> rules, BaselineStore frozen) {
    this.references = references;
    this.catalog = catalog;
    this.rules = rules;
    this.frozen = frozen;
  }

  /** Whether the running cerco gates with this rule. */
  boolean gates(String ruleId) {
    return rules.contains(ruleId);
  }

  /** How many places that exist the text names. */
  int places(String text) {
    return references.in(text).size();
  }

  /** Whether the rule lost the findings of this autopsy, or has some frozen in the files that were fixed. */
  boolean marked(String ruleId, Solved solved) {
    return ruleId.equals(solved.ruleId()) || frozen.read(ruleId).keys().stream()
        .anyMatch(key -> solved.files().contains(Key.parse(key).file()));
  }

  /** Whether an autopsy with this id is filed. */
  boolean filed(String autopsyId) {
    return catalog.holds(autopsyId);
  }

  /** The rule a filed autopsy asks for, following `same-as:`; empty when none. */
  String proposes(String autopsyId) {
    return new Backlog(catalog).proposes(autopsyId);
  }
}
