package com.fpetrola.cerco.model;

import java.util.Set;

/**
 * What the baseline froze, as a rule may ask it: the keys of one rule's findings. The baseline answers it and keeps
 * its format to itself; a rule that asks reads no file.
 */
public interface Frozen {

  /** Nothing frozen: what a survey or a test measures. */
  Frozen NOTHING = rule -> Set.of();

  /** The keys of the rule's findings the baseline holds. */
  Set<String> keysOf(String rule);
}
