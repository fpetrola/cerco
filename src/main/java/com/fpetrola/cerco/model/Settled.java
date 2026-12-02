package com.fpetrola.cerco.model;

import java.util.List;
import java.util.stream.Stream;

/**
 * What reconciling one rule's harvest with the baseline says: the new findings, those that await a person's
 * signature instead, how many went away, how many stand.
 */
public record Settled(List<Finding> fresh, List<Finding> unsigned, int solved, int frozen) {
  /** Nothing settled yet: where a run's totals start. */
  public static final Settled NOTHING = new Settled(List.of(), 0, 0);

  public Settled {
    fresh = List.copyOf(fresh);
    unsigned = List.copyOf(unsigned);
  }

  /** What a baseline settled: nothing in it awaits a signature. */
  public Settled(List<Finding> fresh, int solved, int frozen) {
    this(fresh, List.of(), solved, frozen);
  }

  /** This and another rule's settling together: the totals of a run across rules. */
  public Settled plus(Settled other) {
    return new Settled(Stream.concat(fresh.stream(), other.fresh.stream()).toList(),
        Stream.concat(unsigned.stream(), other.unsigned.stream()).toList(), solved + other.solved,
        frozen + other.frozen);
  }
}
