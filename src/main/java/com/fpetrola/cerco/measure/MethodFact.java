package com.fpetrola.cerco.measure;

import java.util.EnumMap;
import java.util.Map;

/** What the mirror keeps of one instance method with a body, once its tree is gone. */
record MethodFact(String type, String name, MethodShape.Forward forward, Map<MethodFact.Count, Integer> counts,
    boolean usesItsObject) {

  /** What is counted of a method. */
  enum Count { STATEMENTS, DECISIONS, PARAMETERS, NESTING, CONDITIONALS, TYPE_DECISIONS, LOOPS, WALKS }

  /** The facts of a method of that type, with the type decisions that count for it. */
  static MethodFact of(String type, String name, MethodShape shape, int typeDecisions) {
    Map<Count, Integer> counts = new EnumMap<>(Count.class);
    counts.put(Count.STATEMENTS, shape.statements());
    counts.put(Count.DECISIONS, shape.decisions());
    counts.put(Count.PARAMETERS, shape.parameters());
    counts.put(Count.NESTING, shape.nesting());
    counts.put(Count.CONDITIONALS, shape.conditionals());
    counts.put(Count.TYPE_DECISIONS, typeDecisions);
    counts.put(Count.LOOPS, shape.loops());
    counts.put(Count.WALKS, shape.handedWalks());
    return new MethodFact(type, name, shape.forwards(), counts, shape.usesItsObject());
  }

  int count(Count which) {
    return counts.get(which);
  }

  /** The operation it implements, by name and arity. */
  String operation() {
    return name + "/" + count(Count.PARAMETERS);
  }
}
