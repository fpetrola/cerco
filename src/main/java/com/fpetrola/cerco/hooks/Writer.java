package com.fpetrola.cerco.hooks;

import java.util.List;

/**
 * One way a simple command shows that it writes: each knows its own command (git, find, sed…) and which of its
 * arguments make it write, and says no to any other command.
 */
interface Writer {

  /** Whether the command named {@code head}, with these words (the name among them), writes. */
  boolean writes(String head, List<String> words);
}
