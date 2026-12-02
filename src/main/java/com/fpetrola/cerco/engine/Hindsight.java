package com.fpetrola.cerco.engine;

/**
 * What a run knows of the whole project since the last full run: whether it reads the same, and whether files left
 * it. Only a run over the whole project can tell; a run over a part knows {@link #NOTHING}.
 */
record Hindsight(boolean projectSame, boolean filesLeft) {
  /** What a run over a part of the project knows: neither. */
  static final Hindsight NOTHING = new Hindsight(false, false);
}
