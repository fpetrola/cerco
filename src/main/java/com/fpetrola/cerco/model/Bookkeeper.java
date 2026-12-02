package com.fpetrola.cerco.model;

/**
 * Who keeps a rule's baseline, told by each harvest which kind it is: counted findings, or ceilings over measures.
 * A harvest calls the one method of its kind, so nobody asks which kind of rule produced it.
 */
public interface Bookkeeper {

  Settled counted(FoundHarvest harvest);

  Settled ceilinged(MeasuredHarvest harvest);

  int freezeCounted(FoundHarvest harvest);

  int freezeCeilinged(MeasuredHarvest harvest);
}
