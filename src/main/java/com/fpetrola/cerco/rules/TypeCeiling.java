package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.TypeShape;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Measure;
import com.fpetrola.cerco.model.ParsedFile;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * One measure of the grammar taken on each type of a file, nested ones included, keyed by its full name: what the
 * type ceilings share. The measure itself is {@link TypeShape}'s.
 */
final class TypeCeiling {
  private final String unit;
  private final ToIntFunction<TypeShape> measure;

  TypeCeiling(String unit, ToIntFunction<TypeShape> measure) {
    this.unit = unit;
    this.measure = measure;
  }

  /** Each measured type of a file, by its simple name, with its measure. */
  List<Sized> measured(ParsedFile file) {
    List<Sized> measures = new ArrayList<>();
    file.unit().ifPresent(unit -> {
      for (TypeDeclaration<?> type : unit.findAll(TypeDeclaration.class)) {
        measures.add(new Sized(type.getNameAsString(), new TypeShape(type).fields(), measure(file, type)));
      }
    });
    return measures;
  }

  /** The measures of every type of a file. */
  List<Measure> measures(ParsedFile file) {
    return measured(file).stream().map(Sized::measure).toList();
  }

  /** The types of a file that hold instance fields: a facade of nothing but methods is not measured. */
  List<Sized> held(ParsedFile file) {
    return measured(file).stream().filter(sized -> sized.fields() > 0).toList();
  }

  private Measure measure(ParsedFile file, TypeDeclaration<?> type) {
    String name = type.getFullyQualifiedName().orElse(type.getNameAsString());
    int value = measure.applyAsInt(new TypeShape(type));
    return new Measure(Key.of(file.name(), name), file.name(), type.getBegin().map(at -> at.line).orElse(1), value,
        value + " " + unit + " in " + name);
  }

  /** A type's measure, with its simple name and how many fields its instances hold. */
  record Sized(String type, int fields, Measure measure) {
  }
}
