package com.fpetrola.cerco.model;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * Which frozen entries stay in the baseline for this run. In a full run an entry whose file is gone is solved, and
 * one a signed exemption of its rule covers is released, to come back as a finding that exemption covers.
 */
public final class Retention {
  private final Set<String> inScope;
  private final boolean full;
  private final BiPredicate<String, String> released;
  private final Path root;

  /** {@code released} says, for a rule and a file, whether a signed exemption takes the rule's entries out of it. */
  public Retention(Set<String> inScope, boolean full, BiPredicate<String, String> released, Path root) {
    this.inScope = inScope;
    this.full = full;
    this.released = released;
    this.root = root;
  }

  /** The files the run read. */
  public Set<String> inScope() {
    return Collections.unmodifiableSet(inScope);
  }

  /** Whether a frozen entry of the rule is part of the baseline this run reconciles with. */
  public boolean entry(String rule, String key) {
    String file = Key.parse(key).file();
    return !full || (inScope.contains(file) && !released.test(rule, file));
  }

  /** Whether the entry's file left a whole run. */
  public boolean gone(String key) {
    return full && !inScope.contains(Key.parse(key).file());
  }

  /** Whether the entry's file is gone: out of a whole run, or off the disk for a run over a few files. */
  public boolean departed(String key) {
    return full ? gone(key) : !Files.exists(root.resolve(Key.parse(key).file()));
  }
}
