package com.fpetrola.cerco.model;

import java.util.List;

/** The findings of a rule that only finds: it measures nothing. */
public record FoundHarvest(List<Finding> findings) implements Harvest {

  public FoundHarvest {
    findings = List.copyOf(findings);
  }

  @Override
  public List<Measure> measures() {
    return List.of();
  }
}
