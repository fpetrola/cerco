package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Harvest;
import com.fpetrola.cerco.model.ParsedFile;

/**
 * One run of one rule, fed the files one at a time so that only one tree is alive at once. A per-file rule answers
 * as it goes; a project-wide rule remembers what it needs and answers at the end, with its harvest.
 */
public interface Inspection {

  void visit(ParsedFile file);

  /**
   * A file that is not judged, only read for who uses what: a test of the project. No finding comes out of it; most
   * rules have nothing to learn there.
   */
  default void hear(ParsedFile use) {
  }

  /** What the run produced, once every file went through: asked once, at the end. */
  Harvest harvest();
}
