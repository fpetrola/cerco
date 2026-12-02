package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.engine.FullScope;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.report.ConsoleReport;
import com.fpetrola.cerco.report.JsonReport;
import com.fpetrola.cerco.surface.Reach;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.apache.maven.execution.MavenSession;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

/** What every gate goal shares: the session, the settings, the root, the engine, and how a verdict is reported. */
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

  /** Where cerco keeps its files, made once per execution, the first time a goal asks. */
  private Optional<Layout> layout = Optional.empty();

  /** Everything cerco works with over the root, made once per execution, the first time a goal asks. */
  private Optional<Workspace> workspace = Optional.empty();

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
    new LayoutMigration(layout()).migrate();
    run();
  }

  protected abstract void run() throws MojoExecutionException, MojoFailureException;

  protected Settings settings() {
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

  protected Path root() {
    return new RootLocator().locate(project.getBasedir().toPath().toAbsolutePath(),
        Path.of(session.getExecutionRootDirectory()).toAbsolutePath());
  }

  /** Where cerco keeps its files in this project, and what a run leaves under target. */
  protected Layout layout() {
    layout = layout.or(() -> Optional.of(new Layout(root())));
    return layout.orElseThrow();
  }

  /** The baseline, the rules, the signatures, the autopsies, the seal and the engine of this project. */
  protected Workspace workspace() {
    workspace = workspace.or(() -> Optional.of(new Workspace(layout(), settings(),
        session.getTopLevelProject().getVersion(), Clock.systemDefaultZone())));
    return workspace.orElseThrow();
  }

  protected List<SourceFile> sourcesOf(MavenProject module) {
    Stream<String> roots = module.getCompileSourceRoots().stream();
    if (settings().includeTests()) {
      roots = Stream.concat(roots, module.getTestCompileSourceRoots().stream());
    }
    return new SourceTree(root(), settings().generatedGlobs()).under(roots.map(Path::of).toList());
  }

  /** The tests of the reactor: never judged, heard by the rules that ask who uses what. */
  protected List<SourceFile> reactorTests() {
    return new SourceTree(root(), settings().generatedGlobs()).under(session.getProjects().stream()
        .flatMap(module -> module.getTestCompileSourceRoots().stream()).map(Path::of).toList());
  }

  /** The whole reactor as one run reads it: its sources judged, its tests heard. */
  protected Scope reactor() {
    return new FullScope("reactor", reactorSources(), reactorTests());
  }

  protected List<SourceFile> reactorSources() {
    return session.getProjects().stream().flatMap(module -> sourcesOf(module).stream()).toList();
  }

  protected void failIfBaselineDeleted() throws MojoFailureException {
    if (!workspace().frozen() && new GitTree(root()).tracksInHead(layout().frozenMark())) {
      throw new MojoFailureException("cerco: the baseline under .cerco/sealed/baseline is in git's HEAD but not on disk. "
          + "It was deleted, and a fresh freeze would silently accept everything that is wrong today. Restore it "
          + "with `git checkout -- .cerco/sealed/baseline` and fix the findings instead.");
    }
  }

  protected void freezeIfAbsent() {
    if (!workspace().frozen()) {
      int frozen = workspace().engine().freeze(reactor());
      getLog().warn("cerco: no baseline existed, so the project was frozen as it stands: " + frozen
          + " findings and oversize measures across the reactor are now the baseline under .cerco/sealed/baseline. "
          + "Commit that directory. From now on anything new is red, and the baseline only shrinks.");
    }
  }

  protected void report(Outcome outcome) throws MojoFailureException {
    new JsonReport().write(outcome, layout().report(outcome.label()));
    String text = new ConsoleReport(workspace().rules(), workspace().modelsByRule()).render(outcome);
    if (outcome.green()) {
      getLog().info(text.strip());
      return;
    }
    if (hook && outcome.fresh().isEmpty() && outcome.owed().isEmpty()) {
      getLog().warn(text.strip());
      getLog().warn("cerco: nothing here is the agent's to fix, so the hook lets this pass; the build will not "
          + "until a human signs with `mvn cerco:approve`");
      return;
    }
    getLog().error(text);
    throw new MojoFailureException("cerco: " + outcome.fresh().size() + " new finding(s), "
        + outcome.owed().size() + " autopsy(ies) owed and " + outcome.problems().size() + " problem(s) in "
        + outcome.label() + "; the report is above");
  }
}
