package com.fpetrola.cerco.model;

import java.util.List;

/** The findings of a rule that only finds: it measures nothing, and may leave something to be done after the run. */
public record FoundHarvest(List<Finding> findings, Aftermath aftermath) implements Harvest {

  public FoundHarvest {
    findings = List.copyOf(findings);
  }

  /** Findings that leave nothing to be done. */
  public FoundHarvest(List<Finding> findings) {
    this(findings, Aftermath.NONE);
  }

  @Override
  public List<Measure> measures() {
    return List.of();
  }
}
