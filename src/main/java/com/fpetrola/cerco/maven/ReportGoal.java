package com.fpetrola.cerco.maven;

import org.apache.maven.plugin.MojoFailureException;

/** A goal that only reads and tells: its text goes to standard output, as it is, and nothing is judged. */
abstract class ReportGoal extends AbstractCercoMojo {

  @Override
  protected final void run() throws MojoFailureException {
    System.out.print(text());
  }

  protected abstract String text() throws MojoFailureException;
}
