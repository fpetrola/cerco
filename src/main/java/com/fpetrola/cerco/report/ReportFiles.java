package com.fpetrola.cerco.report;

import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.io.TextFile;
import com.fpetrola.cerco.model.Layout;

/**
 * What a run leaves under target/cerco by its label: the JSON report, for what reads reports, and the text the console
 * said, for a person who did not see the console (a hook's) and for an agent whose report was cut.
 */
public final class ReportFiles {
  private final Layout layout;

  public ReportFiles(Layout layout) {
    this.layout = layout;
  }

  /** Writes the outcome as JSON and the text as it was rendered, beside it. */
  public void write(Outcome outcome, String text) {
    new JsonReport().write(outcome, layout.report(outcome.label()));
    new TextFile(layout.text(outcome.label()), "the report " + layout.text(outcome.label())).write(text);
  }

  /** Where the text of a run with this label is, as a message names it. */
  public String where(String label) {
    return layout.fromRoot(layout.text(label));
  }
}
