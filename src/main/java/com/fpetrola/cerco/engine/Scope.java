package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.exemptions.Unused;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Retention;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.project.Recall;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import com.fpetrola.cerco.surface.Proposal;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * What one run looks at: the whole project ({@link FullScope}) or a part of it, a module or the files just edited
 * ({@link PartialScope}). Everything a run does differently over one or the other, the scope answers to the engine;
 * to anyone else it is only its label and its files. The tests are never judged, only heard by the rules that ask who
 * uses what.
 */
public abstract sealed class Scope permits FullScope, PartialScope {
  private final String label;
  private final List<SourceFile> files;
  private final List<SourceFile> tests;

  Scope(String label, List<SourceFile> files, List<SourceFile> tests) {
    this.label = label;
    this.files = List.copyOf(files);
    this.tests = List.copyOf(tests);
  }

  public final String label() {
    return label;
  }

  public final List<SourceFile> files() {
    return List.copyOf(files);
  }

  public final List<SourceFile> tests() {
    return List.copyOf(tests);
  }

  /** The names of the files looked at, as the baseline knows them. */
  public final Set<String> names() {
    return files.stream().map(SourceFile::name).collect(Collectors.toSet());
  }

  /** The rules that can answer over these files: every one over the whole project, the per-file ones over a part. */
  abstract List<Rule> rulesOf(RuleCatalog rules);

  /**
   * Of the active rules, those this run judges, when {@code arrived} are the ones the freeze never saw; tells the log
   * what became of these.
   */
  abstract List<Rule> adopted(List<Rule> active, List<Rule> arrived, RunLog log);

  /** Which frozen entries stay in the baseline; {@code released} says which a signed exemption takes out of it. */
  abstract Retention retention(BiPredicate<String, String> released, Path root);

  /** Before the files are fed: what the run starts from, told to the log. */
  abstract void recalled(Pass pass, Recall recall, RunLog log);

  /** After the files are fed: what the run leaves for the next ones. */
  abstract void learnt(Pass pass, Recall recall);

  /** The solved keys whose code changed, as the witness tells them for this run. */
  abstract List<Solved> fixedInCode(Witness witness, List<Solved> solved, DigestSheet sheet);

  /** Keeps what the run read as witness. */
  abstract void witness(Witness witness, DigestSheet sheet);

  /** Settles the proposal of the surface the seal lacks with what the run found unsigned. */
  abstract void propose(Proposal proposal, List<Finding> unsigned);

  /** What the run makes of a signed exemption that covered nothing. */
  abstract Unused unused();
}
