package com.fpetrola.cerco.report;

import com.fpetrola.cerco.autopsy.Backlog;
import com.fpetrola.cerco.autopsy.Catalog;

/** The rules the project's autopsies propose, most asked first: what a human reads to decide the gate's next rule. */
public final class BacklogText {

  public String render(Catalog catalog) {
    StringBuilder out = new StringBuilder("cerco autopsies: " + catalog.done().size() + " filed in .cerco/autopsies/\n");
    new Backlog(catalog).wanted().forEach(wanted -> out.append("\n").append(wanted.ruleId()).append("  asked by ")
        .append(wanted.autopsies().size()).append(": ").append(String.join(", ", wanted.autopsies())));
    out.append("\n\nEach one is a cause found while fixing a finding. A rule asked for by unrelated fixes is the gate's "
        + "next rule.\n");
    return out.toString();
  }
}
