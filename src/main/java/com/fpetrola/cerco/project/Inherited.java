package com.fpetrola.cerco.project;

/** A method a type inherits: the project type above it that declares it, and the method as declared there. */
public record Inherited(Declared type, Operation operation) {
}
