package com.fpetrola.cerco.rules;

/** A method as a call reaches it without types: its name and how many arguments it takes. */
public record Overload(String name, int arity) {

  /** How the rules key it: `name/arity`. */
  public String key() {
    return name + "/" + arity;
  }
}
