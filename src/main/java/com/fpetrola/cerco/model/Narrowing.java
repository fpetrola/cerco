package com.fpetrola.cerco.model;

/**
 * Whether a finding at a spot is a frozen one at another spot grown smaller, so it stays frozen: what a rule whose
 * finding names a whole group (a package cycle) says when the group lost members.
 */
@FunctionalInterface
public interface Narrowing {
  /** Plain findings never narrow. */
  Narrowing NEVER = (frozenSpot, spot) -> false;

  boolean narrows(String frozenSpot, String spot);
}
