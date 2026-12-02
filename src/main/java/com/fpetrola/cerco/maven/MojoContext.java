package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.function.Supplier;

/**
 * What a goal works with over the root, made once per execution: where cerco keeps its files, the settings, the
 * workspace, the reactor's sources and the clock. The settings and what is made of them wait until a goal asks: a
 * goal that does not use them does not fail on a wrong one.
 */
final class MojoContext {
  private final Path root;
  private final Layout layout;
  private final Clock clock;
  private final Once<Settings> settings;
  private final Once<Workspace> workspace;
  private final Once<ScopeChoice> scopes;

  MojoContext(Path root, Supplier<Settings> settings, Supplier<String> version, Clock clock,
      Supplier<List<ModuleRoots>> reactor) {
    this.root = root;
    this.layout = new Layout(root);
    this.clock = clock;
    this.settings = new Once<>(settings);
    this.workspace = new Once<>(() -> new Workspace(layout, this.settings.get(), version.get(), clock));
    this.scopes = new Once<>(() -> new ScopeChoice(root, this.settings.get(), reactor.get()));
  }

  Path root() {
    return root;
  }

  Layout layout() {
    return layout;
  }

  Clock clock() {
    return clock;
  }

  Settings settings() {
    return settings.get();
  }

  /** The baseline, the rules, the signatures, the autopsies, the seal and the engine of this project. */
  Workspace workspace() {
    return workspace.get();
  }

  /** Which sources of the reactor a goal reads. */
  ScopeChoice scopes() {
    return scopes.get();
  }

  /** What keeps the baseline from being lost or forgotten. */
  BaselineGuard guard() {
    return new BaselineGuard(workspace(), layout, new GitTree(root));
  }
}
