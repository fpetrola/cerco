package com.fpetrola.cerco.model;

/** How much of a rule the baseline froze, by how the rule's baseline is kept: counted keys, or ceilings. */
public interface FrozenCount {

  int counted(String rule);

  int ceilinged(String rule);
}
