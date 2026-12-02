package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Where;
import java.util.Set;

/**
 * One thing a module offers to others: a type, or a method, constructor, record component, enum constant or field
 * of one. Its signature is the line a seal keeps, and says the name a caller uses, to tell whether anyone does; its
 * exposure says at what reach it is surface; it sits at a place of a file.
 */
public record Member(Signature signature, Exposure exposure, Set<Hint> hints, Where where) {

  public Member {
    hints = Set.copyOf(hints);
  }

  /** Whether this member is surface at that reach: an interface or a method of one, or open enough. */
  public boolean within(Reach reach) {
    return exposure.within(reach);
  }

  boolean says(Hint hint) {
    return hints.contains(hint);
  }

  boolean isType() {
    return signature.isType();
  }

  /** How a caller says it. */
  String name() {
    return signature.name();
  }

  /** Whether it is the declaration of that name at that line. */
  public boolean declaredAs(String name, int line) {
    return where.line() == line && name().equals(name);
  }

  /** A finding of a rule at this member, keyed by its signature. */
  public Finding finding(String rule, String detail) {
    return where.finding(rule, detail);
  }
}
