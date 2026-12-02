package com.fpetrola.cerco.baseline;

import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Retention;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;

/**
 * What a run over a few files keeps of the baseline: all of it, since it cannot tell a file it did not read from one
 * that left. Only a file gone from the disk departed.
 */
public final class PartialRetention implements Retention {
  private final Set<String> inScope;
  private final Path root;

  public PartialRetention(Set<String> inScope, Path root) {
    this.inScope = inScope;
    this.root = root;
  }

  @Override
  public Set<String> inScope() {
    return Collections.unmodifiableSet(inScope);
  }

  @Override
  public boolean entry(String rule, String key) {
    return true;
  }

  @Override
  public boolean gone(String key) {
    return false;
  }

  @Override
  public boolean departed(String key) {
    return !Files.exists(root.resolve(Key.parse(key).file()));
  }
}
