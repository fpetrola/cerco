package com.fpetrola.cerco.baseline;

import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Retention;
import java.util.Collections;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * What a run over the whole project keeps of the baseline: the entries of the files it read. An entry whose file is
 * gone is solved, and one a signed exemption of its rule covers is released, to come back as a finding that exemption
 * covers.
 */
public final class FullRetention implements Retention {
  private final Set<String> inScope;
  private final BiPredicate<String, String> released;

  /** {@code released} says, for a rule and a file, whether a signed exemption takes the rule's entries out of it. */
  public FullRetention(Set<String> inScope, BiPredicate<String, String> released) {
    this.inScope = inScope;
    this.released = released;
  }

  @Override
  public Set<String> inScope() {
    return Collections.unmodifiableSet(inScope);
  }

  @Override
  public boolean entry(String rule, String key) {
    String file = Key.parse(key).file();
    return inScope.contains(file) && !released.test(rule, file);
  }

  @Override
  public boolean gone(String key) {
    return !inScope.contains(Key.parse(key).file());
  }

  @Override
  public boolean departed(String key) {
    return gone(key);
  }
}
