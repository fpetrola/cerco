package com.fpetrola.cerco.project;

/** An operation a type of the project offers beyond itself: not private, static or not. */
public record Offer(Declared type, Operation operation) {
}
