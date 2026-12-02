package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.exemptions.Approval;
import com.fpetrola.cerco.exemptions.ExemptionsFile;
import com.fpetrola.cerco.exemptions.Loaded;
import com.fpetrola.cerco.model.Digest;
import com.fpetrola.cerco.model.Settings;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;

/**
 * The exemptions of a project and a person's signature over them and over the configuration: what a run reads as
 * {@link Signed}, and what approve writes.
 */
public final class Signing {
  private final ExemptionsFile exemptions;
  private final Path approval;
  private final Settings settings;

  public Signing(ExemptionsFile exemptions, Path approval, Settings settings) {
    this.exemptions = exemptions;
    this.approval = approval;
    this.settings = settings;
  }

  /** The exemptions as they stand for one run. */
  Signed signed() {
    return new Signed(exemptions, approval, configDigest(), settings.isDefault());
  }

  /** The exemptions as written, with what is wrong with them. */
  public Loaded load() {
    return exemptions.load();
  }

  /** A person signs these exemptions and, when it is not the defaults, the configuration. */
  public void approve(Loaded loaded, String approver, LocalDate day) {
    Approval.of(loaded.digest(), Optional.of(configDigest()).filter(digest -> !settings.isDefault()), approver, day)
        .write(approval);
  }

  /** Where the signature is kept. */
  public Path approvalFile() {
    return approval;
  }

  /** The configuration as a person signing it reads it: the defaults, or every value it sets. */
  public String configuration() {
    return settings.isDefault() ? "defaults" : settings.fingerprint();
  }

  /** The digest of the configuration a signature covers. */
  public String configDigest() {
    return Digest.of(settings.fingerprint()).hex();
  }
}
