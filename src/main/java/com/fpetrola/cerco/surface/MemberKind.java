package com.fpetrola.cerco.surface;

/**
 * How a member reaches others, which decides at what reach it is surface: a promise an interface makes (an interface,
 * or a method of one), an entrance into the module that needs no instance (a constructor, a static method), or any
 * other offer.
 */
public enum MemberKind {
  PROMISE, ENTRANCE, OFFER
}
