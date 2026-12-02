package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.exemptions.Applied;
import com.fpetrola.cerco.exemptions.Approval;
import com.fpetrola.cerco.exemptions.Context;
import com.fpetrola.cerco.exemptions.Exemption;
import com.fpetrola.cerco.exemptions.Exempting;
import com.fpetrola.cerco.exemptions.ExemptionsFile;
import com.fpetrola.cerco.exemptions.Unused;
import com.fpetrola.cerco.model.Finding;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The exemptions as they stand for this run: loaded, and valid only when a human's signature matches them and the
 * configuration. A valid exemption also releases what it covers from the baseline of a run over the whole project
 * (the scope's {@link com.fpetrola.cerco.model.Retention} asks), so that a frozen finding a human decided to exempt
 * becomes an exempted one, visibly, and the baseline shrinks by it.
 */
final class Signed {
  private final List<Exemption> exemptions;
  private final List<String> problems;

  Signed(ExemptionsFile file, Path approvalFile, String configDigest, boolean configIsDefault) {
    var loaded = file.load();
    List<String> found = new ArrayList<>(loaded.problems());
    found.addAll(Approval.read(approvalFile).problems(loaded.digest(), configDigest, configIsDefault));
    this.exemptions = loaded.exemptions();
    this.problems = List.copyOf(found);
  }

  /** The fresh findings with the exemptions spoken for them, when the signature holds; untouched when not. */
  Applied applied(List<Finding> fresh, Context context, Unused unused) {
    return valid() ? new Exempting(exemptions, context).apply(fresh, unused) : Applied.untouched(fresh);
  }

  /** What is wrong with the exemptions or their signature, as a list the run goes on adding to. */
  List<String> problemsSoFar() {
    return new ArrayList<>(problems);
  }

  boolean valid() {
    return problems.isEmpty();
  }

  /** Whether a frozen entry of this rule in this file leaves the baseline to be covered by an exemption instead. */
  boolean releases(String ruleId, String file) {
    return valid() && exemptions.stream().anyMatch(exemption -> exemption.covers(ruleId, file));
  }
}
