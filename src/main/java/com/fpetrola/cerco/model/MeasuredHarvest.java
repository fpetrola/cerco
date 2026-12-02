package com.fpetrola.cerco.model;

import java.util.List;

/**
 * The sizes a budget rule measured, every one of them, and its default ceiling: the baseline keeps a ceiling for
 * what it froze over the default.
 */
public record MeasuredHarvest(String rule, int ceiling, List<Measure> measures) implements Harvest {

  public MeasuredHarvest {
    measures = List.copyOf(measures);
  }

  /** Without a baseline, everything over the default ceiling is a finding. */
  @Override
  public List<Finding> findings() {
    return measures.stream().filter(measure -> measure.value() > ceiling).map(measure -> measure.over(ceiling, rule))
        .toList();
  }

  @Override
  public Settled settleWith(Bookkeeper keeper) {
    return keeper.ceilinged(this);
  }

  @Override
  public int freezeWith(Bookkeeper keeper) {
    return keeper.freezeCeilinged(this);
  }
}
