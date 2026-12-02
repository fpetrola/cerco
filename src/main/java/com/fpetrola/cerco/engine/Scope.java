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
 * ({@link PartialScope}). Everything a run does differently over one or the other, the scope answers. The tests are
 * never judged, only heard by the rules that ask who uses what.
 */
public sealed interface Scope permits FullScope, PartialScope {

  String label();

  List<SourceFile> files();

  List<SourceFile> tests();

  /** The names of the files looked at, as the baseline knows them. */
  default Set<String> names() {
    return files().stream().map(SourceFile::name).collect(Collectors.toSet());
  }

  /** The rules that can answer over these files: every one over the whole project, the per-file ones over a part. */
  List<Rule> rulesOf(RuleCatalog rules);

  /**
   * Of the active rules, those this run judges, when {@code arrived} are the ones the freeze never saw; says what
   * became of these among the notes.
   */
  List<Rule> adopted(List<Rule> active, List<Rule> arrived, List<String> notes);

  /** Which frozen entries stay in the baseline; {@code released} says which a signed exemption takes out of it. */
  Retention retention(BiPredicate<String, String> released, Path root);

  /** Before the files are fed: what the run starts from, told among the notes. */
  void recalled(Pass pass, Recall recall, List<String> notes);

  /** After the files are fed: what the run leaves for the next ones. */
  void learnt(Pass pass, Recall recall);

  /** The solved keys whose code changed, as the witness tells them for this run. */
  List<Solved> fixedInCode(Witness witness, List<Solved> solved, Digests digests);

  /** Keeps what the run read as witness. */
  void witness(Witness witness, Digests digests);

  /** Settles the proposal of the surface the seal lacks with what the run found unsigned. */
  void propose(Proposal proposal, List<Finding> unsigned);

  /** What the run makes of a signed exemption that covered nothing. */
  Unused unused();
}
