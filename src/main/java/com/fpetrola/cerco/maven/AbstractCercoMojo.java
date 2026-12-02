package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.report.ConsoleReport;
import com.fpetrola.cerco.report.GateVerdict;
import com.fpetrola.cerco.report.JsonReport;
import com.fpetrola.cerco.surface.Reach;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.apache.maven.execution.MavenSession;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

/**
 * What every goal shares: the session, the settings read from the configuration, the context made of them once per
 * execution, and for the gate goals the guard of the baseline and how a verdict is reported. A goal reads its
 * parameters and delegates.
 */
public abstract class AbstractCercoMojo extends AbstractMojo {

  @Parameter(defaultValue = "${session}", readonly = true, required = true)
  protected MavenSession session;

  @Parameter(defaultValue = "${project}", readonly = true, required = true)
  protected MavenProject project;

  /** Skips the gate. The agent cannot pass it: the guard hook refuses the property, and the build logs the skip. */
  @Parameter(property = "cerco.skip", defaultValue = "false")
  private boolean skip;

  /** Set by the Claude Code hooks. A red that only a human can clear (an unsigned exemptions file) then warns instead of blocking. */
  @Parameter(property = "cerco.hook", defaultValue = "false")
  private boolean hook;

  /** What the goal works with over the root, made when it executes. */
  private MojoContext context;

  /** Lines a file may have before it is a finding (default 400). Changing it needs a signature (approve). */
  @Parameter
  private Integer fileCeiling;

  /** Lines a method or constructor may have (default 40). Changing it needs a signature (approve). */
  @Parameter
  private Integer methodCeiling;

  /** Type-name suffixes that name a utility class (default Util, Utils, Helper, Helpers, Manager, Impl, Common, Misc, Tools). */
  @Parameter
  private List<String> utilitySuffixes;

  /** Method-name prefixes that mark a static factory (default of, from, parse, create, valueOf, copyOf). */
  @Parameter
  private List<String> factoryPrefixes;

  /** Globs, relative to the root, of generated sources the gate ignores (default target, generated-sources, generated). */
  @Parameter
  private List<String> generated;

  /** How many exemptions .cerco/exemptions.yaml may hold at once (default 10). */
  @Parameter
  private Integer maxExemptions;

  /** Whether test sources are gated too (default false). */
  @Parameter
  private Boolean includeTests;

  /** Rule ids switched off for this project (default none). Needs a signature (approve), like every non-default. */
  @Parameter
  private List<String> disabledRules;

  /**
   * Whether a fixed finding owes an autopsy (default true): a form in .cerco/autopsies/pending saying what model was missing
   * and which rule would catch it, without which the gate stays red. Switching it off needs a signature (approve).
   */
  @Parameter
  private Boolean autopsies;

  /**
   * Rules proposed by filed autopsies that a person decided not to build (default none): until a rule proposed is
   * in the running cerco or declined here, the gate stays red. Declining needs a signature (approve).
   */
  @Parameter
  private List<String> declinedRules;

  /**
   * Seals the surface of every module at this reach (interfaces, promises, public or all; default none): a member others can
   * use and a person did not sign is a finding that only a signature or taking it back clears. Needs a signature.
   */
  @Parameter
  private String sealedSurface;

  @Override
  public final void execute() throws MojoExecutionException, MojoFailureException {
    if (skip) {
      getLog().warn("cerco: skipped by cerco.skip, the design gate did not run");
      return;
    }
    context = new MojoContext(new RootLocator().locate(project.getBasedir().toPath().toAbsolutePath(),
        Path.of(session.getExecutionRootDirectory()).toAbsolutePath()), this::settings,
        () -> session.getTopLevelProject().getVersion(), Clock.systemDefaultZone(),
        () -> session.getProjects().stream().map(ModuleRoots::of).toList());
    new LayoutMigration(context.layout()).migrate();
    run();
  }

  protected abstract void run() throws MojoExecutionException, MojoFailureException;

  /** The root, the settings, the workspace and the reactor's sources of this execution. */
  MojoContext context() {
    return context;
  }

  private Settings settings() {
    Settings defaults = Settings.DEFAULTS;
    return new Settings(
        Optional.ofNullable(fileCeiling).orElse(defaults.fileCeiling()),
        Optional.ofNullable(methodCeiling).orElse(defaults.methodCeiling()),
        listOr(utilitySuffixes, defaults.utilitySuffixes()),
        listOr(factoryPrefixes, defaults.factoryPrefixes()),
        listOr(generated, defaults.generatedGlobs()),
        Optional.ofNullable(maxExemptions).orElse(defaults.maxExemptions()),
        Optional.ofNullable(includeTests).orElse(defaults.includeTests()),
        listOr(disabledRules, defaults.disabledRules()),
        Optional.ofNullable(autopsies).orElse(defaults.autopsies()),
        listOr(declinedRules, defaults.declinedRules()),
        Optional.ofNullable(sealedSurface).filter(word -> !word.isBlank()).map(String::strip).map(this::reach));
  }

  /** A reach the configuration names, which has to be one cerco knows: a typo must not switch the seal off. */
  private String reach(String word) {
    return Reach.from(word).map(Reach::word).orElseThrow(() -> new IllegalArgumentException("cerco: sealedSurface "
        + "is '" + word + "'; it has to be interfaces, promises, public or all"));
  }

  private List<String> listOr(List<String> configured, List<String> fallback) {
    return configured == null || configured.isEmpty() ? fallback : List.copyOf(configured);
  }

  /** The gate's first step: a deleted baseline stops it, and a missing one is frozen over the whole reactor. */
  protected void guardTheBaseline() throws MojoFailureException {
    BaselineGuard guard = context.guard();
    guard.requirePresent();
    guard.freezeIfAbsent(context.scopes(), new LogVoice(getLog()));
  }

  /** Runs the gate over the scope, writes the JSON report, says the verdict and fails the build when it is red. */
  protected void gate(Scope scope) throws MojoFailureException {
    Workspace workspace = context.workspace();
    Outcome outcome = workspace.engine().run(scope);
    new JsonReport().write(outcome, context.layout().report(outcome.label()));
    Optional<String> refusal = new GateVerdict(new ConsoleReport(workspace.rules(), workspace.modelsByRule()), hook)
        .told(outcome, new LogVoice(getLog()));
    if (refusal.isPresent()) {
      throw new MojoFailureException(refusal.get());
    }
  }
}
