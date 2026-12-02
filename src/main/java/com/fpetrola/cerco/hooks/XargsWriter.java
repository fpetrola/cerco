package com.fpetrola.cerco.hooks;

import java.util.List;
import java.util.Set;

/** An {@code xargs} that runs one of the writing commands over whatever the pipe feeds it. */
record XargsWriter(Set<String> writers) implements Writer {

  @Override
  public boolean writes(String head, List<String> words) {
    return head.equals("xargs") && words.stream().anyMatch(writers::contains);
  }
}
