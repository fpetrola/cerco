package com.fpetrola.cerco.hooks;

import java.util.List;
import java.util.Set;

/** A {@code find} that deletes what it finds or runs a command over it. */
record FindWriter() implements Writer {
  private static final Set<String> ACTIONS = Set.of("-delete", "-exec", "-execdir", "-ok", "-okdir");

  @Override
  public boolean writes(String head, List<String> words) {
    return head.equals("find") && words.stream().anyMatch(ACTIONS::contains);
  }
}
