package com.fpetrola.cerco.model;

import java.util.Optional;

/**
 * The line a gate run under a hook says when it passes though red, because only a person can clear it: the summary,
 * after a mark. The gate says it as an error, so Maven's -q lets it through; the hook reads it back from Maven's
 * output and shows the summary to the person. Both reach this and nothing else of the other.
 */
public record HookNotice(String summary) {
  private static final String MARK = "cerco hook notice: ";

  /** The notice a line of Maven's output is, its log level already taken off; none when it is not marked. */
  public static Optional<HookNotice> parse(String said) {
    return said.startsWith(MARK) ? Optional.of(new HookNotice(said.substring(MARK.length()).strip()))
        : Optional.empty();
  }

  public String line() {
    return MARK + summary;
  }
}
