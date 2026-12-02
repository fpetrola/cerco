package com.fpetrola.cerco.model;

import java.util.List;
import java.util.stream.Stream;

/** What reconciling one rule's harvest with the baseline says: the new findings, how many went away, how many stand. */
public record Settled(List<Finding> fresh, int solved, int frozen) {
  /** Nothing settled yet: where a run's totals start. */
  public static final Settled NOTHING = new Settled(List.of(), 0, 0);

  public Settled {
    fresh = List.copyOf(fresh);
  }

  /** This and another rule's settling together: the totals of a run across rules. */
  public Settled plus(Settled other) {
    return new Settled(Stream.concat(fresh.stream(), other.fresh.stream()).toList(), solved + other.solved,
        frozen + other.frozen);
  }
}
