package com.fpetrola.cerco.model;

/**
 * What a rule's run leaves to be done once the run is judged, handed over with its harvest: the run that made it
 * follows it after every ledger is settled, so that judging writes nothing.
 */
public interface Aftermath {

  /** Nothing left to do: what almost every harvest leaves. */
  Aftermath NONE = () -> { };

  void follow();
}
