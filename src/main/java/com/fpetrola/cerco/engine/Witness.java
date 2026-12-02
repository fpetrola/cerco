package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.Solved;
import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.baseline.DigestBook;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.rules.RuleCatalog;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * What the gate remembers between runs of the code and of itself, in its {@link DigestBook}. With it, a frozen
 * finding that went away while its code stayed the same is told apart from one that was fixed: the rule changed, not
 * the code, and it goes to the {@link LooseningRecord}. That, a frozen rule this cerco no longer has, and defaults
 * that changed are a person's to accept (approve), never the agent's: the agent can write cerco's code, and loosening
 * a rule must not pass for fixing a finding.
 */
public final class Witness {
  private final BaselineStore store;
  private final DigestBook book;
  private final LooseningRecord loosening;
  private final RuleCatalog rules;
  private final Set<String> projectWide;

  public Witness(BaselineStore store, RuleCatalog rules) {
    this.store = store;
    this.book = new DigestBook(store);
    this.loosening = new LooseningRecord(store);
    this.rules = rules;
    this.projectWide = rules.projectWide();
  }

  /**
   * The solved keys whose code changed in a run over the whole project. The others are recorded as loosened: a
   * per-file finding whose file has the digest it had, a project-wide one when no file of the project changed since
   * the last full run, and any finding of a file that is now generated, since saying a tool wrote it is no fix and a
   * person accepts it. A project-wide finding gone in a run that lost files (they left the project, for another
   * repository) is neither: its other half left with them, and nothing was fixed.
   */
  List<Solved> fixedInWhole(List<Solved> solved, DigestSheet sheet) {
    Map<String, String> before = book.files();
    return fixed(solved, sheet, before, new Hindsight(book.projectIs(sheet.ofAll()), sheet.lostSince(before)));
  }

  /**
   * The solved keys whose code changed in a run over part of the project, which can neither tell the whole project
   * stayed the same nor that files left it: a project-wide finding gone counts as fixed.
   */
  List<Solved> fixedInPart(List<Solved> solved, DigestSheet sheet) {
    return fixed(solved, sheet, book.files(), Hindsight.NOTHING);
  }

  private List<Solved> fixed(List<Solved> solved, DigestSheet sheet, Map<String, String> before, Hindsight known) {
    List<Solved> loosened = new ArrayList<>();
    List<Solved> fixed = new ArrayList<>();
    for (Solved one : solved.stream().filter(one -> !(known.filesLeft() && projectWide.contains(one.ruleId())))
        .toList()) {
      Map<Boolean, List<String>> untouched = one.keys().stream().collect(Collectors.partitioningBy(key ->
          sheet.isGenerated(Key.parse(key).file()) || (projectWide.contains(one.ruleId()) ? known.projectSame()
              : sheet.sameAsIn(before, Key.parse(key).file()))));
      loosened.add(new Solved(one.ruleId(), untouched.get(true)));
      fixed.add(new Solved(one.ruleId(), untouched.get(false)));
    }
    loosening.add(loosened);
    return fixed;
  }

  /** Keeps the digests of the files a run over part of the project read, beside those already kept. */
  void recordSome(DigestSheet sheet) {
    book.keepSome(sheet.over(book.files()));
  }

  /** Keeps the digests of a run that read the whole project, in place of what was kept, and the project's own. */
  void recordAll(DigestSheet sheet) {
    book.keepAll(sheet.over(Map.of()), sheet.ofAll());
  }

  /** What only a person can settle: rules gone from this cerco, changed defaults, findings a rule stopped seeing. */
  public List<String> problems() {
    List<String> problems = new ArrayList<>();
    Set<String> vanished = vanished();
    if (!vanished.isEmpty()) {
      problems.add("rules frozen in the baseline that this cerco no longer has: " + vanished + ". A rule does not "
          + "go away by itself: a person accepts it with `mvn cerco:approve`, which drops their baselines");
    }
    book.defaultsChanged().ifPresent(problems::add);
    loosening.problem().ifPresent(problems::add);
    return problems;
  }

  /** A person accepted what problems() said: the rules gone, the defaults as they are, the findings loosened. */
  public void accept() {
    store.unfreeze(vanished());
    book.acceptDefaults();
    loosening.clear();
  }

  private Set<String> vanished() {
    Set<String> vanished = new TreeSet<>(store.frozenRules());
    vanished.removeAll(rules.known());
    return vanished;
  }
}
