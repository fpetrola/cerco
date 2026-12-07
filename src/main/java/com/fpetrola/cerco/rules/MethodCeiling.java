package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.MethodShape;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Measure;
import com.fpetrola.cerco.model.ParsedFile;
import com.github.javaparser.ast.body.CallableDeclaration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * One measure of the grammar taken on each method of a file, keyed by the method: what the method ceilings share.
 * The measure itself is {@link MethodShape}'s, the same the survey's mirror shows.
 */
final class MethodCeiling {
  private final String unit;
  private final ToIntFunction<MethodShape> measure;
  private final Predicate<CallableDeclaration<?>> measured;

  /** A measure in that unit of the methods and constructors that pass. */
  MethodCeiling(String unit, ToIntFunction<MethodShape> measure, Predicate<CallableDeclaration<?>> measured) {
    this.unit = unit;
    this.measure = measure;
    this.measured = measured;
  }

  List<Measure> measured(ParsedFile file) {
    List<Measure> measures = new ArrayList<>();
    file.unit().ifPresent(unit -> {
      for (CallableDeclaration<?> callable : unit.findAll(CallableDeclaration.class)) {
        if (measured.test(callable)) {
          measures.add(measure(file, callable));
        }
      }
    });
    return measures;
  }

  private Measure measure(ParsedFile file, CallableDeclaration<?> callable) {
    Method method = new Method(callable);
    int value = measure.applyAsInt(new MethodShape(callable));
    return new Measure(Key.of(file.name(), method.member()), file.name(), method.line(), value,
        value + " " + unit + " in " + method.member());
  }
}
