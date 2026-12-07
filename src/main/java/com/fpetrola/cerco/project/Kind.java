package com.fpetrola.cerco.project;

/**
 * What sort of type a declaration is, and what that sort means to whoever reads a hierarchy. An abstract class is a
 * sort of its own: what a run before 0.38.0 kept says {@code CLASS} for it.
 */
public enum Kind {
  CLASS(false, false, false), ABSTRACT(false, false, true), INTERFACE(true, false, true), ENUM(false, true, false),
  RECORD(false, false, false), ANNOTATION(false, false, false);

  private final boolean onlyPromises;
  private final boolean closed;
  private final boolean madeBelow;

  Kind(boolean onlyPromises, boolean closed, boolean madeBelow) {
    this.onlyPromises = onlyPromises;
    this.closed = closed;
    this.madeBelow = madeBelow;
  }

  /** A type nothing is made of but through a subtype: an interface or an abstract class. */
  public boolean madeBelow() {
    return madeBelow;
  }

  /** A type that says what its members do and does none of it: an interface. */
  public boolean onlyPromises() {
    return onlyPromises;
  }

  /** A type whose instances are all named where it is declared: an enum. */
  public boolean isClosed() {
    return closed;
  }
}
