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
public record FullScope(String label, List<SourceFile> files, List<SourceFile> tests) implements Scope {

  /** The whole project with no tests to hear. */
  public FullScope(String label, List<SourceFile> files) {
    this(label, files, List.of());
  }

  @Override
  public List<Rule> rulesOf(RuleCatalog rules) {
    return rules.all();
  }

  @Override
  public List<Rule> adopted(List<Rule> active, List<Rule> arrived, List<String> notes) {
    arrived.forEach(rule -> notes.add("rule " + rule.id() + " is new to this project: its current findings were "
        + "frozen into the baseline now, and only shrink from here"));
    return active;
  }

  @Override
  public Retention retention(BiPredicate<String, String> released, Path root) {
    return new FullRetention(names(), released);
  }

  @Override
  public void recalled(Pass pass, Recall recall, List<String> notes) {
    // a whole run learns the project from its own files
  }

  @Override
  public void learnt(Pass pass, Recall recall) {
    pass.sawEveryFile();
    pass.leaveFor(recall);
  }

  @Override
  public List<Solved> fixedInCode(Witness witness, List<Solved> solved, Digests digests) {
    return witness.fixedInWhole(solved, digests);
  }

  @Override
  public void witness(Witness witness, Digests digests) {
    witness.recordAll(digests);
  }

  @Override
  public void propose(Proposal proposal, List<Finding> unsigned) {
    proposal.settle(unsigned);
  }

  @Override
  public Unused unused() {
    return Unused.STALE;
  }
}
