package com.fpetrola.cerco.measure;

import java.util.Map;
import java.util.Optional;

/**
 * What the mirror shows of one module: how many instance methods with a body it has; how statements, decisions,
 * parameters and nesting spread over them; constructor parameters; methods and fields per type; the deepest chain of
 * extends; its shares; how many redefinitions there are per decision on a type; and how many static methods pass
 * no-static-method only by the prefix of their name.
 */
public record Profile(int methods, Map<Measured, Spread> spreads, int depth, Map<Share, Double> shares,
    Optional<Double> redefinitionsPerTypeDecision, int prefixOnly) {

  /** What spreads over a module. */
  public enum Measured { STATEMENTS, DECISIONS, PARAMETERS, NESTING, CONSTRUCTOR_PARAMETERS, TYPE_METHODS, TYPE_FIELDS }

  public Spread spread(Measured measured) {
    return spreads.get(measured);
  }

  public double share(Share share) {
    return shares.get(share);
  }
}
