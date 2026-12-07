package com.fpetrola.cerco.project;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A type of the project as its source declares it: its full name, what it extends or implements, the subtypes it
 * permits when it is sealed, its fields with their declared types, its methods, its constants (an enum's, or the
 * static fields of any other type), the top-level type it sits in and its file. Its simple name is the last part of
 * its full one.
 */
public record Declared(String qualified, Kind kind, List<String> supertypes, List<String> permits,
    Map<String, String> fields, List<Operation> operations, List<String> constants, String top, String file) {

  /** What a run before 0.38.0 kept permits nothing. */
  public Declared {
    permits = permits == null ? List.of() : permits;
  }

  /** How many of its fields each instance keeps: its fields and a record's components, not its static fields. */
  public int instanceFields() {
    return isEnum() ? fields.size() : (int) fields.keySet().stream().filter(name -> !constants.contains(name)).count();
  }

  /** Whether all each instance keeps is one field of that primitive: `Chord(String text)` keeps only a `String`. */
  public boolean keepsOnly(String primitive) {
    return fields.entrySet().stream().filter(field -> !constants.contains(field.getKey())).map(Map.Entry::getValue)
        .toList().equals(List.of(primitive));
  }

  /** The names under which it gives out that primitive: its fields of it and its queries that answer it. */
  public List<String> namesOf(String primitive) {
    return Stream.concat(fields.entrySet().stream().filter(field -> field.getValue().equals(primitive))
        .map(Map.Entry::getKey), operations.stream().filter(operation -> operation.takesNothing()
        && operation.returns().equals(primitive)).map(Operation::name)).distinct().toList();
  }

  /** The simple name: what follows the last dot of the full one. */
  public String name() {
    return qualified.substring(qualified.lastIndexOf('.') + 1);
  }

  /** Whether nothing is made of the type but through a subtype: an interface or an abstract class. */
  public boolean isAbstract() {
    return kind.madeBelow();
  }

  /** The package the type is declared in: its full name up to the first type in it. */
  public String home() {
    int own = qualified.lastIndexOf("." + top + (nested() ? "." : ""));
    return own < 0 ? "" : qualified.substring(0, own);
  }

  /** Whether the type sits inside another, which can name it bare from anywhere it reaches. */
  public boolean nested() {
    return !top.equals(name());
  }

  /** The Maven module the type lives in: what comes before the source root in its path. */
  public String module() {
    return new Location(file).module();
  }

  /**
   * The operations this type offers beyond itself: every one that is not private. What a run before 0.38.0 kept
   * does not say which are private (they read as {@link Dispatch#CONCRETE}), so all of them are offered until the
   * next whole run.
   */
  public List<Offer> offers() {
    return operations.stream().filter(operation -> operation.dispatch() != Dispatch.PRIVATE)
        .map(operation -> new Offer(this, operation)).toList();
  }

  /** The types its operations of one parameter take: what it could accept or visit. */
  public List<String> takenAlone() {
    return operations.stream().filter(operation -> operation.parameters().size() == 1)
        .map(operation -> operation.parameters().get(0)).distinct().toList();
  }

  /** What a subtype inherits from it, by name: its operations neither static nor private. */
  public List<String> inherited() {
    return operations.stream().filter(Operation::inheritable).map(operation -> operation.name() + "()").toList();
  }

  /** Whether all it hands its subtypes is nothing, or only accessors: an abstraction with nothing to do. */
  public boolean hollow() {
    return operations.stream().filter(Operation::inheritable).allMatch(Operation::accessor);
  }

  /** Its operations that take one member of the family alone. */
  public List<Operation> visitsOf(Family family) {
    return operations.stream().filter(operation -> operation.parameters().size() == 1)
        .filter(operation -> family.holds(operation.parameters().get(0))).toList();
  }

  /** Whether this is an interface with two or more operations, each taking one member of the family alone. */
  public boolean visits(Family family) {
    return isInterface() && visitsOf(family).size() >= 2;
  }

  /** Whether this type declares the method by that name taking that many arguments. */
  public boolean declares(String operation, int arguments) {
    return operations.stream().anyMatch(declared -> declared.is(operation, arguments));
  }

  public boolean isInterface() {
    return kind.onlyPromises();
  }

  public boolean isRecord() {
    return kind == Kind.RECORD;
  }

  public boolean isEnum() {
    return kind.isClosed();
  }

  /** The visitor this type accepts, when it declares `accept(SomethingVisitor)`. */
  public Optional<String> visitor() {
    return operations.stream().filter(operation -> operation.name().equals("accept"))
        .filter(operation -> operation.parameters().size() == 1).map(operation -> operation.parameters().get(0))
        .filter(parameter -> parameter.endsWith("Visitor")).findFirst();
  }

  /** The declared type of a field of this type, by simple name. */
  public Optional<String> field(String name) {
    return Optional.ofNullable(fields.get(name));
  }

  /** What a method of this type answers with, when only one method has that name. */
  public Optional<String> answer(String operation) {
    List<String> answers = operations.stream().filter(declared -> declared.name().equals(operation))
        .map(Operation::returns).distinct().toList();
    return answers.size() == 1 ? Optional.of(answers.get(0)) : Optional.empty();
  }
}
