package com.fpetrola.cerco.model;

import java.util.List;

/** The findings of a rule that counts them: the baseline keeps how many of each key it froze. */
public record FoundHarvest(String rule, List<Finding> findings) implements Harvest {

  public FoundHarvest {
    findings = List.copyOf(findings);
  }

  @Override
  public Settled settleWith(Bookkeeper keeper) {
    return keeper.counted(this);
  }

  @Override
  public int freezeWith(Bookkeeper keeper) {
    return keeper.freezeCounted(this);
  }
}
