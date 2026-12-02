package com.fpetrola.cerco.hooks;

import java.util.List;
import java.util.Set;

/** A git subcommand that rewrites the working tree: the first word after {@code git} that is not an option. */
record GitWriter() implements Writer {
  private static final Set<String> SUBCOMMANDS = Set.of("checkout", "restore", "rm", "clean", "stash", "reset",
      "update-index", "mv", "apply", "revert", "switch");

  @Override
  public boolean writes(String head, List<String> words) {
    return head.equals("git") && words.stream().skip(1).filter(word -> !word.startsWith("-")).findFirst()
        .map(SUBCOMMANDS::contains).orElse(false);
  }
}
