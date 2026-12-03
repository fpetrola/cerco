package com.fpetrola.cerco.engine;

import java.util.Optional;

/**
 * A problem of a run that only a person clears, with `mvn cerco:approve` at a terminal: what it is, said short (the
 * surface proposal, a baseline change), and the problem as the report says it. The step that says the problem knows
 * it is a person's, so the one line a person sees can lead with it without reading the text. Signing is not always
 * all: a fault of an exemption is mended in exemptions.yaml first, and the line says so.
 */
public record Waiting(String what, String problem) {
  /** What a fault of an exemption, or of the file holding them, waits for: an edit of that file, then a signature. */
  public static final String EXEMPTIONS = "exemptions";

  /** The file a person edits before signing for this, when signing alone does not mend it. */
  public Optional<String> editedFirst() {
    return what.equals(EXEMPTIONS) ? Optional.of("exemptions.yaml") : Optional.empty();
  }
}
