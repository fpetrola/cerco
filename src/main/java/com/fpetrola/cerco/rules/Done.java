package com.fpetrola.cerco.rules;

import com.github.javaparser.ast.expr.BinaryExpr;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What is done on a primitive with operators, by kind: arithmetic, comparisons and concatenations. */
record Done(int arithmetic, int comparisons, int concatenations) {
  private static final Set<BinaryExpr.Operator> COMPARING = Set.of(BinaryExpr.Operator.EQUALS,
      BinaryExpr.Operator.NOT_EQUALS, BinaryExpr.Operator.LESS, BinaryExpr.Operator.GREATER,
      BinaryExpr.Operator.LESS_EQUALS, BinaryExpr.Operator.GREATER_EQUALS);
  private static final Set<String> JOINED = Set.of("String");

  /** One operation on a primitive of that type: a `+` on a String joins, a comparison compares, the rest computes. */
  static Done of(BinaryExpr.Operator operator, String type) {
    if (COMPARING.contains(operator)) {
      return new Done(0, 1, 0);
    }
    return JOINED.contains(type) && operator == BinaryExpr.Operator.PLUS ? new Done(0, 0, 1) : new Done(1, 0, 0);
  }

  Done plus(Done other) {
    return new Done(arithmetic + other.arithmetic, comparisons + other.comparisons,
        concatenations + other.concatenations);
  }

  int total() {
    return arithmetic + comparisons + concatenations;
  }

  /** As a finding says it: the total, and the kinds that are not zero. */
  String said() {
    String kinds = Stream.of(arithmetic + " arithmetic", comparisons + " comparison", concatenations
        + " concatenation").filter(kind -> !kind.startsWith("0 ")).collect(Collectors.joining(", "));
    return total() + " operations are done on it" + (kinds.isEmpty() ? "" : " (" + kinds + ")");
  }
}
