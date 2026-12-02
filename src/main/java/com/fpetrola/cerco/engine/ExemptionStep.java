package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.exemptions.Applied;
import com.fpetrola.cerco.exemptions.Context;
import com.fpetrola.cerco.model.Finding;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * The exemptions' side of a run: what is wrong with them or their signature, told first among the problems, and,
 * when the signature holds, what they say of the fresh findings on the day and at the version of the run.
 */
final class ExemptionStep {
  private final Signing signing;
  private final String projectVersion;
  private final Clock clock;

  ExemptionStep(Signing signing, String projectVersion, Clock clock) {
    this.signing = signing;
    this.projectVersion = projectVersion;
    this.clock = clock;
  }

  /** The exemptions as they stand for this run; what is wrong with them goes to the log. */
  Signed signed(RunLog log) {
    Signed signed = signing.signed();
    log.problemEach(signed.problems());
    return signed;
  }

  /** The fresh findings with the exemptions spoken for them; the scope says what an unused one is. */
  Applied applied(Signed signed, List<Finding> fresh, Scope scope) {
    return signed.applied(fresh, new Context(LocalDate.now(clock), projectVersion, 0), scope.unused());
  }
}
