package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.autopsy.Catalog;
import com.fpetrola.cerco.report.BacklogText;
import org.apache.maven.plugins.annotations.Mojo;

/** The rules the project's autopsies propose, most asked first: what a human reads to decide the gate's next rule. */
@Mojo(name = "autopsies", aggregator = true)
public final class AutopsiesMojo extends ReportGoal {

  @Override
  protected String text() {
    return new BacklogText().render(new Catalog(context().layout().autopsies()));
  }
}
