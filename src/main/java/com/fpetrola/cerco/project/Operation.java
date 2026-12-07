package com.fpetrola.cerco.project;

import java.util.List;

/**
 * A method as its type declares it: its name, the types it takes and the type it answers with, by simple name; the
 * shape of its body; and whether a subtype inherits it (it is neither static nor private). What a run of 0.35.0 kept
 * has neither: its body reads as {@link Body#OTHER} and it reads as not inheritable, so a query by inheritance finds
 * nothing in it until the next whole run.
 */
public record Operation(String name, List<String> parameters, String returns, Body body, boolean inheritable) {

  /** What an older run kept has no body: it reads as one that does something. */
  public Operation {
    body = body == null ? Body.OTHER : body;
  }

  public boolean takesNothing() {
    return parameters.isEmpty();
  }

  /** Whether this is the method by that name taking that many arguments. */
  public boolean is(String operation, int arguments) {
    return name.equals(operation) && parameters.size() == arguments;
  }
}
