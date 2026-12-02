package com.fpetrola.cerco.model;

import java.util.Set;

/**
 * Which frozen entries stay in the baseline for this run, and which of them left with their file. A run over the
 * whole project and one over a few files answer differently; each scope of a run has its own.
 */
public interface Retention {

  /** The files the run read. */
  Set<String> inScope();

  /** Whether a frozen entry of the rule is part of the baseline this run reconciles with. */
  boolean entry(String rule, String key);

  /** Whether the entry's file left a whole run. */
  boolean gone(String key);

  /** Whether the entry's file is gone: out of a whole run, or off the disk for a run over a few files. */
  boolean departed(String key);
}
