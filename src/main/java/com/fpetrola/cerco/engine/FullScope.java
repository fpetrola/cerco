package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.FullRetention;
import com.fpetrola.cerco.exemptions.Unused;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.project.Recall;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import com.fpetrola.cerco.surface.Proposal;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * A run over the whole project: project-wide rules run, rules the freeze never saw are frozen now, a frozen entry
 * whose file is gone is solved, what it learns about the project is left for runs over a part, and an exemption that
 * covers nothing is stale.
 */
public final class FullScope extends Scope {

  public FullScope(String label, List<SourceFile> files, List<SourceFile> tests) {
    super(label, files, tests);
  }

  /** The whole project with no tests to hear. */
  public FullScope(String label, List<SourceFile> files) {
    this(label, files, List.of());
  }

  @Override
  List<Rule> rulesOf(RuleCatalog rules) {
    return rules.all();
  }

  @Override
  List<Rule> adopted(List<Rule> active, List<Rule> arrived, RunLog log) {
    arrived.forEach(rule -> log.note("rule " + rule.id() + " is new to this project: its current findings were "
        + "frozen into the baseline now, and only shrink from here"));
    return active;
  }

  @Override
  Retention retention(BiPredicate<String, String> released, Path root) {
    return new FullRetention(names(), released);
  }

  @Override
  void recalled(Pass pass, Recall recall, RunLog log) {
    // a whole run learns the project from its own files
  }

  @Override
  void learnt(Pass pass, Recall recall) {
    pass.sawEveryFile();
    pass.leaveFor(recall);
  }

  @Override
  List<Solved> fixedInCode(Witness witness, List<Solved> solved, DigestSheet sheet) {
    return witness.fixedInWhole(solved, sheet);
  }

  @Override
  void witness(Witness witness, DigestSheet sheet) {
    witness.recordAll(sheet);
  }

  @Override
  void propose(Proposal proposal, List<Finding> unsigned) {
    proposal.settle(unsigned);
  }

  @Override
  Unused unused() {
    return Unused.STALE;
  }
}
