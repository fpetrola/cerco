package com.fpetrola.cerco.report;

import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.model.HookNotice;
import java.util.List;
import java.util.Optional;

/**
 * How a run of the gate ends: green is said and passes; red stops the build with a one-line reason, except that under
 * a hook a red that only a person can clear (nothing new, no autopsy owed, every problem waiting for a person) is said
 * as a warning and lets the agent carry on, since nothing in it is the agent's to fix. Maven runs quiet under a hook,
 * so the warnings are not heard there: the summary line is said once more, marked with a {@link HookNotice},
 * for the hook to show the person. The report is rendered once, said and left in its files; under a hook the reason
 * is the summary line, which names the file the whole report is in.
 */
public final class GateVerdict {
  private final ConsoleReport report;
  private final boolean hook;
  private final ReportFiles files;

  /** The report the verdict is told with, whether a Claude Code hook ran the gate, and where the report is left. */
  public GateVerdict(ConsoleReport report, boolean hook, ReportFiles files) {
    this.report = report;
    this.hook = hook;
    this.files = files;
  }

  /** Says the outcome with the voice; the reason the build stops, when it does. */
  public Optional<String> told(Outcome outcome, Voice voice) {
    String text = report.render(outcome);
    files.write(outcome, text);
    if (outcome.green()) {
      voice.info(text.strip());
      return Optional.empty();
    }
    if (hook && outcome.onlyAPersonCanClear()) {
      voice.warn(text.strip());
      voice.warn("cerco: nothing here is the agent's to fix, so the hook lets this pass; the build will not "
          + "until a human " + edits(outcome) + "signs with `mvn cerco:approve`");
      voice.error(new HookNotice(summary(outcome)).line());
      return Optional.empty();
    }
    voice.error(text);
    return Optional.of(refusal(outcome));
  }

  /** Why the build stops: under a hook the summary line, at a terminal a count that points at the report above. */
  private String refusal(Outcome outcome) {
    if (hook) {
      return summary(outcome);
    }
    return "cerco: " + outcome.fresh().size() + " new finding(s), " + outcome.owed().size()
        + " autopsy(ies) owed and " + outcome.problems().size() + " problem(s) in " + outcome.label()
        + "; the report is above";
  }

  /** What a human edits before signing, said as the start of the sentence, or nothing when signing is all. */
  private static String edits(Outcome outcome) {
    List<String> edited = outcome.editedFirst();
    return edited.isEmpty() ? "" : "edits " + String.join(" and ", edited) + " and ";
  }

  private String summary(Outcome outcome) {
    return new Summary(outcome, files.where(outcome.label())).line();
  }
}
