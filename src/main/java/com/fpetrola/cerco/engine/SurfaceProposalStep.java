package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.surface.Proposal;
import java.util.List;

/**
 * The surface the seal lacks goes into the one proposal, rewritten as the scope says. While the proposal lacks
 * something, the findings are the agent's, and what it lacks is noted; once it is complete they await a person's
 * signature, and the agent may stop.
 */
final class SurfaceProposalStep {
  private final Proposal proposal;

  SurfaceProposalStep(Proposal proposal) {
    this.proposal = proposal;
  }

  /** Of the findings the seal lacks, those that await a person's signature: all of them, or none. */
  List<Finding> awaiting(List<Finding> unsigned, Scope scope, RunLog log) {
    scope.propose(proposal, unsigned);
    if (unsigned.isEmpty()) {
      return List.of();
    }
    List<String> missing = proposal.missing();
    if (!missing.isEmpty()) {
      log.noteEach(missing);
      return List.of();
    }
    log.waits("surface proposal", ".cerco/surface/pending/proposal.md is complete: a person reads it and signs with `mvn cerco:approve`, "
        + "or says no and the new members are taken back. Not yours; tell them and stop.");
    return unsigned;
  }
}
