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
import java.util.List;

/**
 * The exemptions as they stand for this run: loaded, and valid only when a human's signature matches them and the
 * configuration. A valid exemption also releases what it covers from the baseline of a run over the whole project
 * (the scope's {@link com.fpetrola.cerco.model.Retention} asks), so that a frozen finding a human decided to exempt
 * becomes an exempted one, visibly, and the baseline shrinks by it.
 */
final class Signed {
  /** What a fault of an exemption, or of the file that holds them, waits for, said short. */
  static final String EXEMPTIONS = "exemptions";
  private final List<Exemption> exemptions;
  private final List<String> wrong;
  private final List<String> unsigned;

  Signed(ExemptionsFile file, Path approvalFile, String configDigest, boolean configIsDefault) {
    var loaded = file.load();
    this.wrong = List.copyOf(loaded.problems());
    this.unsigned = List.copyOf(Approval.read(approvalFile).problems(loaded.digest(), configDigest,
        configIsDefault));
    this.exemptions = loaded.exemptions();
  }

  /** The fresh findings with the exemptions spoken for them, when the signature holds; untouched when not. */
  Applied applied(List<Finding> fresh, Context context, Unused unused) {
    return valid() ? new Exempting(exemptions, context).apply(fresh, unused) : Applied.untouched(fresh);
  }

  /**
   * Tells the log what is wrong: the exemptions' own faults, then the signature. Both wait for a person: the file is
   * sealed, so only one mends it, and only one signs.
   */
  void told(RunLog log) {
    log.waitEach(EXEMPTIONS, wrong);
    log.waitEach("unsigned exemptions or configuration", unsigned);
  }

  boolean valid() {
    return wrong.isEmpty() && unsigned.isEmpty();
  }

  /** Whether a frozen entry of this rule in this file leaves the baseline to be covered by an exemption instead. */
  boolean releases(String ruleId, String file) {
    return valid() && exemptions.stream().anyMatch(exemption -> exemption.covers(ruleId, file));
  }
}
