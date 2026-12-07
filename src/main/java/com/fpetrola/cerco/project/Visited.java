package com.fpetrola.cerco.project;

import java.util.List;

/** A visitor of the project and the family it visits. */
public record Visited(Declared visitor, Family family) {

  /** Its visits of the family. */
  public List<Operation> visits() {
    return visitor.visitsOf(family);
  }

  /** Its visits left empty by default. */
  public List<Operation> emptyByDefault() {
    return visits().stream().filter(Operation::emptyByDefault).toList();
  }
}
