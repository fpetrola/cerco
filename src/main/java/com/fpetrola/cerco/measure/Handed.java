package com.fpetrola.cerco.measure;

import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.ImportTable;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * What a method is handed, its parameters' types resolved against the project through the imports of its file: a
 * type the file imports from a library is not the project's homonym, one written with its outer type is the
 * project's, one of the same package needs no import. What cannot be told is not the project's. The parameter it
 * works on is the one it sends most messages to, the first of a tie; the owner of "move it to" (OOP grammar, P08).
 */
public final class Handed {
  /** Where a type outside the project comes from. */
  public enum Origin { JDK, LIBRARY }

  private final CallableDeclaration<?> callable;
  private final ImportTable imports;
  private final Project project;

  public Handed(CallableDeclaration<?> callable, CompilationUnit unit, Project project) {
    this.callable = callable;
    this.imports = new ImportTable(unit);
    this.project = project;
  }

  /** The parameters whose type is one of the project's. */
  public List<Parameter> ofTheProject() {
    return callable.getParameters().stream().filter(parameter -> declared(parameter.getType()).isPresent()).toList();
  }

  /** The parameters whose type, or a type argument of it (`List<Row>`), is one of the project's. */
  public List<Parameter> holdingTheProject() {
    return callable.getParameters().stream().filter(parameter -> types(parameter.getType())
        .anyMatch(type -> declared(type).isPresent())).toList();
  }

  /** The project type of the parameter, among those, sent most messages; nothing when none is sent one. */
  public Optional<Declared> workedOn(List<Parameter> among) {
    return dominant(among).flatMap(parameter -> declared(parameter.getType()));
  }

  /** Where the type of the parameter sent most messages comes from, when it is a class outside the project. */
  public Optional<Origin> outside() {
    return dominant(callable.getParameters()).map(Parameter::getType).flatMap(Type::toClassOrInterfaceType)
        .filter(type -> declared(type).isEmpty()).map(this::origin);
  }

  private Origin origin(ClassOrInterfaceType type) {
    String full = imports.name(type).qualified().orElse("java.lang." + type.getNameAsString());
    return full.startsWith("java.") || full.startsWith("javax.") ? Origin.JDK : Origin.LIBRARY;
  }

  private Optional<Parameter> dominant(List<Parameter> among) {
    return among.stream().filter(parameter -> messages(parameter) > 0)
        .max(Comparator.comparingLong(this::messages).thenComparing(parameter -> -among.indexOf(parameter)));
  }

  private long messages(Parameter parameter) {
    return callable.findAll(MethodCallExpr.class, call -> call.getScope().flatMap(Expression::toNameExpr)
        .map(NameExpr::getNameAsString).filter(parameter.getNameAsString()::equals).isPresent()).size();
  }

  private Optional<Declared> declared(Type type) {
    return type.toClassOrInterfaceType().flatMap(this::declared);
  }

  private Optional<Declared> declared(ClassOrInterfaceType type) {
    return project.declared(imports.name(type));
  }

  /** A type and the type arguments written in it, at any depth. */
  private Stream<ClassOrInterfaceType> types(Type type) {
    return type.findAll(ClassOrInterfaceType.class).stream();
  }
}
