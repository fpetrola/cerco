package com.fpetrola.cerco.rules;

/**
 * The methods of every Java object through which code asks or compares types: `equals`, `getClass`, `Class.cast`.
 * The rules recognise them by name, and the names are written here only.
 */
enum ObjectProtocol {
  /** `a.equals(b)`: one object compared with another. */
  EQUALS("equals"),
  /** `x.getClass()`: an object asked for its class. */
  GET_CLASS("getClass"),
  /** `Type.class.cast(x)`, `Type.class::cast`: a cast spelled as a call. */
  CAST("cast");

  private final String name;

  ObjectProtocol(String name) {
    this.name = name;
  }

  /** Whether a method by that name is this one. */
  boolean names(String called) {
    return name.equals(called);
  }
}
