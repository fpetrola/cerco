package com.fpetrola.cerco.maven;

import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;

/**
 * The gate in the build: runs the per-file rules over this module at verify, freezing the whole reactor first if no
 * baseline exists yet. A single-module project at the root also gets the project-wide rules here.
 */
@Mojo(name = "check", defaultPhase = LifecyclePhase.VERIFY, threadSafe = true)
public final class CheckMojo extends AbstractCercoMojo {

  @Override
  protected void run() throws MojoFailureException {
    guardTheBaseline();
    if ("pom".equals(project.getPackaging())) {
      return;
    }
    gate(context().scopes().forModule(ModuleRoots.of(project)));
  }
}
