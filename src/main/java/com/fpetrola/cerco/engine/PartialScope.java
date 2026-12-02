package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.PartialRetention;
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
import java.util.stream.Collectors;

/**
 * A run over a part of the project, a module or the files just edited: only the per-file rules run, starting from
 * what the last whole run learnt; rules the freeze never saw wait for the next whole run, so that a module's worth of
 * findings is not mistaken for the project's; the baseline is kept whole but for files gone from the disk; and an
 * exemption that covers nothing may cover what the run did not read.
 */
public final class PartialScope extends Scope {

  public PartialScope(String label, List<SourceFile> files, List<SourceFile> tests) {
    super(label, files, tests);
  }

  /** A part with no tests to hear. */
  public PartialScope(String label, List<SourceFile> files) {
    this(label, files, List.of());
  }

  @Override
  List<Rule> rulesOf(RuleCatalog rules) {
    return rules.perFile();
  }

  @Override
  List<Rule> adopted(List<Rule> active, List<Rule> arrived, RunLog log) {
    log.note("rules without a baseline yet, skipped until a full run (mvn cerco:audit) freezes them: "
        + arrived.stream().map(Rule::id).collect(Collectors.joining(", ")));
    return active.stream().filter(rule -> !arrived.contains(rule)).toList();
  }

  @Override
  Retention retention(BiPredicate<String, String> released, Path root) {
    return new PartialRetention(names(), root);
  }

  @Override
  void recalled(Pass pass, Recall recall, RunLog log) {
    pass.remember(recall).ifPresent(log::note);
  }

  @Override
  void learnt(Pass pass, Recall recall) {
    // what a part shows of the project is not the project
  }

  @Override
  List<Solved> fixedInCode(Witness witness, List<Solved> solved, DigestSheet sheet) {
    return witness.fixedInPart(solved, sheet);
  }

  @Override
  void witness(Witness witness, DigestSheet sheet) {
    witness.recordSome(sheet);
  }

  @Override
  void propose(Proposal proposal, List<Finding> unsigned) {
    // the proposal is rewritten only from the whole project
  }

  @Override
  Unused unused() {
    return Unused.UNSEEN;
  }
}
