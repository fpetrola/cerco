package com.fpetrola.cerco.report;

import com.fpetrola.cerco.engine.Outcome;
import java.util.Optional;

/**
 * How a run of the gate ends: green is said and passes; red stops the build with a one-line reason, except that under
 * a hook a red that is only a person's to clear (nothing new, no autopsy owed) is said as a warning and lets the agent
 * carry on, since nothing in it is the agent's to fix.
 */
public final class GateVerdict {
  private final ConsoleReport report;
  private final boolean hook;

  /** The report the verdict is told with, and whether a Claude Code hook ran the gate. */
  public GateVerdict(ConsoleReport report, boolean hook) {
    this.report = report;
    this.hook = hook;
  }

  /** Says the outcome with the voice; the reason the build stops, when it does. */
  public Optional<String> told(Outcome outcome, Voice voice) {
    String text = report.render(outcome);
    if (outcome.green()) {
      voice.info(text.strip());
      return Optional.empty();
    }
    if (hook && outcome.fresh().isEmpty() && outcome.owed().isEmpty()) {
      voice.warn(text.strip());
      voice.warn("cerco: nothing here is the agent's to fix, so the hook lets this pass; the build will not "
          + "until a human signs with `mvn cerco:approve`");
      return Optional.empty();
    }
    voice.error(text);
    return Optional.of("cerco: " + outcome.fresh().size() + " new finding(s), " + outcome.owed().size()
        + " autopsy(ies) owed and " + outcome.problems().size() + " problem(s) in " + outcome.label()
        + "; the report is above");
  }
}
