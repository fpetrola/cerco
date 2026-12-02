package com.fpetrola.cerco.surface;

/** How exposed a member is: who can name it, and how it reaches them. */
public record Exposure(Openness openness, MemberKind kind) {

  /** Whether a member so exposed is surface at that reach. */
  boolean within(Reach reach) {
    return reach.least(kind).filter(least -> openness.compareTo(least) >= 0).isPresent();
  }
}
