package com.fpetrola.cerco.project;

import java.util.List;

/**
 * A method as its type declares it: its name, the types it takes and their names, the type it answers with, by
 * simple name; the shape of its body; whether a subtype inherits it (it is neither static nor private); and how a
 * call to it is dispatched. What a run of 0.35.0 kept has no body nor inheritance: its body reads as
 * {@link Body#OTHER} and it reads as not inheritable, so a query by inheritance finds nothing in it until the next
 * whole run. What a run before 0.38.0 kept has no parameter names and reads as {@link Dispatch#CONCRETE}.
 */
public record Operation(String name, List<String> parameters, List<String> parameterNames, String returns, Body body,
    boolean inheritable, Dispatch dispatch) {

  /** What an older run kept lacks what it did not know: each part reads as its neutral value. */
  public Operation {
    parameterNames = parameterNames == null ? List.of() : parameterNames;
    body = body == null ? Body.OTHER : body;
    dispatch = dispatch == null ? Dispatch.CONCRETE : dispatch;
  }

  /** A default with no statement: what every implementation that does not write its own silently does. */
  public boolean emptyByDefault() {
    return dispatch.byDefault() && body.empty();
  }

  /** A query of a part: no arguments, an answer, and a name that says it gets, is or has. */
  public boolean accessor() {
    return takesNothing() && !returns.equals("void") && name.matches("(get|is|has)[A-Z].*");
  }

  public boolean takesNothing() {
    return parameters.isEmpty();
  }

  /** Whether this is the method by that name taking that many arguments. */
  public boolean is(String operation, int arguments) {
    return name.equals(operation) && parameters.size() == arguments;
  }
}
