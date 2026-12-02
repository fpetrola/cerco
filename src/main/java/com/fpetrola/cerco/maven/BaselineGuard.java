package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.report.Voice;
import org.apache.maven.plugin.MojoFailureException;

/**
 * The baseline before a gate runs: a project without one is frozen as it stands, once; a project whose baseline git
 * knows and the disk lacks had it deleted, and is stopped instead of being frozen again over what is wrong today.
 */
final class BaselineGuard {
  private final Workspace workspace;
  private final Layout layout;
  private final GitTree git;

  BaselineGuard(Workspace workspace, Layout layout, GitTree git) {
    this.workspace = workspace;
    this.layout = layout;
    this.git = git;
  }

  void requirePresent() throws MojoFailureException {
    if (!workspace.frozen() && git.tracksInHead(layout.frozenMark())) {
      throw new MojoFailureException("cerco: the baseline under .cerco/sealed/baseline is in git's HEAD but not on disk. "
          + "It was deleted, and a fresh freeze would silently accept everything that is wrong today. Restore it "
          + "with `git checkout -- .cerco/sealed/baseline` and fix the findings instead.");
    }
  }

  void freezeIfAbsent(ScopeChoice scopes, Voice voice) {
    if (!workspace.frozen()) {
      int frozen = workspace.engine().freeze(scopes.whole());
      voice.warn("cerco: no baseline existed, so the project was frozen as it stands: " + frozen
          + " findings and oversize measures across the reactor are now the baseline under .cerco/sealed/baseline. "
          + "Commit that directory. From now on anything new is red, and the baseline only shrinks.");
    }
  }
}
