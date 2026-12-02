package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.report.ExplainText;
import org.apache.maven.plugins.annotations.Mojo;

/** Every rule the gate applies, what it protects, how to satisfy it, and how much of it the baseline froze. */
@Mojo(name = "explain", aggregator = true)
public final class ExplainMojo extends AbstractCercoMojo {

  @Override
  protected void run() {
    Workspace workspace = workspace();
    System.out.print(new ExplainText().render(workspace.rules(), workspace.store()));
  }
}
