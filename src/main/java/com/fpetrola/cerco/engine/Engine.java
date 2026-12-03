package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.Owed;
import com.fpetrola.cerco.exemptions.Applied;
import com.fpetrola.cerco.model.Finding;
import java.util.ArrayList;
import java.util.List;

/**
 * One gate over one root: feeds the scope's files through every rule one at a time, reconciles with the baseline
 * (which only shrinks), lets the approved exemptions speak, and answers with an outcome. Each of those is a step of
 * its own, handed in made; what each step has to tell besides findings goes to the run's {@link RunLog}.
 */
public final class Engine {
  private final Reading reading;
  private final Ledgering ledgering;
  private final ExemptionStep exemptions;
  private final AutopsyDebt debt;
  private final SurfaceProposalStep surface;
  private final Witnessing witnessing;

  /** Made by the {@link Workspace} of a root, which builds every step once and hands them here. */
  Engine(Reading reading, Ledgering ledgering, ExemptionStep exemptions, AutopsyDebt debt,
      SurfaceProposalStep surface, Witnessing witnessing) {
    this.reading = reading;
    this.ledgering = ledgering;
    this.exemptions = exemptions;
    this.debt = debt;
    this.surface = surface;
    this.witnessing = witnessing;
  }

  public Outcome run(Scope scope) {
    long start = System.nanoTime();
    RunLog log = new RunLog();
    Pass pass = reading.pass(scope, log);
    Signed signed = exemptions.signed(log);
    Tally tally = ledgering.settled(pass, scope, signed);
    List<Owed> owed = debt.owed(witnessing.fixed(scope, tally.solvedKeys(), pass.digests()), signed, log);
    Applied applied = exemptions.applied(signed, tally.fresh(), scope);
    List<Finding> unsigned = tally.unsigned();
    List<Finding> awaiting = surface.awaiting(unsigned, scope, log);
    List<Finding> fresh = new ArrayList<>(applied.remaining());
    unsigned.stream().filter(finding -> !awaiting.contains(finding)).forEach(fresh::add);
    log.waitEach(Waiting.EXEMPTIONS, applied.problems());
    log.noteEach(applied.notes());
    witnessing.witnessed(scope, pass.digests(), log);
    long millis = (System.nanoTime() - start) / 1_000_000;
    return new Outcome(scope.label(), pass.parsed(), fresh, applied.exempted(), tally.solved(), tally.frozen(), owed,
        log.notes(), log.problems(), millis, awaiting, log.forPerson());
  }

  /** Freezes the project as it stands: every current finding and every oversize measure become the baseline. */
  public int freeze(Scope scope) {
    return ledgering.freeze(scope);
  }
}
