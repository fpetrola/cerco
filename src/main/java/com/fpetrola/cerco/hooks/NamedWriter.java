package com.fpetrola.cerco.hooks;

import java.util.List;
import java.util.Set;

/** Commands that write whatever their arguments: {@code rm}, {@code mv}, an interpreter running a script… */
record NamedWriter(Set<String> names) implements Writer {

  @Override
  public boolean writes(String head, List<String> words) {
    return names.contains(head);
  }
}
